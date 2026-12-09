function attendanceApp() {
    return {
        token: localStorage.getItem('att_token') || '',
        user: JSON.parse(localStorage.getItem('att_user') || 'null'),
        loginForm: { username: '', password: '' },
        showPassword: false,
        loginError: '',
        loading: false,

        activeTab: 'attendance',
        daysList: ['MON', 'TUE', 'WED', 'THU', 'FRI'],
        allAgeLevels: ['4-5', '6-7', '8', '9', '10', '11', '12', '13-14', '15-19'],
        tshirtSizes: ['S', 'M', 'L', 'XL', 'XXL', 'XXXL'],

        weekData: { weekId: null, title: '', mondayDate: '', dayDates: {}, students: [] },
        selectedAge: 'ALL',
        searchQuery: '',
        mobileActiveDay: 'MON',

        tshirtSummary: null,
        tshirtFilterDays: '0',
        usersMatrix: [],

        modals: { addStudent: false, csvImport: false, createUser: false },
        editingStudentId: null,
        studentForm: {
            childName: '', parentName: '', parentContact: '',
            member: 'true', churchName: 'Nairobi Central SDA', ageLevel: '6-7', tshirtSize: 'M'
        },
        csvFile: null,
        csvSkipDuplicates: true,
        csvResult: null,
        newUserForm: { fullName: '', username: '', password: '', role: 'TEACHER', allowedAgeLevels: [] },
        toast: { show: false, message: '', type: 'info' },

        async init() {
            this.detectCurrentWeekday();
            if (this.token && this.user) {
                if (this.user.allowedAgeLevels?.length === 1) {
                    this.selectedAge = this.user.allowedAgeLevels[0];
                }
                await this.loadWeekDashboard();
            }
        },

        detectCurrentWeekday() {
            const map = { 1: 'MON', 2: 'TUE', 3: 'WED', 4: 'THU', 5: 'FRI' };
            const today = new Date().getDay();
            this.mobileActiveDay = map[today] || 'MON';
        },

        notify(message, type = 'info') {
            this.toast = { show: true, message, type };
            setTimeout(() => { this.toast.show = false; }, 3200);
        },

        async apiFetch(url, options = {}) {
            const headers = { ...(options.headers || {}) };
            if (this.token) {
                headers['Authorization'] = `Bearer ${this.token}`;
            }
            if (!(options.body instanceof FormData) && !headers['Content-Type']) {
                headers['Content-Type'] = 'application/json';
            }

            const response = await fetch(url, { ...options, headers });
            if (response.status === 401) {
                this.logout();
                throw new Error('Session expired. Please log in again.');
            }
            if (!response.ok) {
                const errBody = await response.json().catch(() => ({}));
                throw new Error(errBody.error || `Request failed (${response.status})`);
            }
            const contentType = response.headers.get('content-type') || '';
            return contentType.includes('application/json') ? response.json() : response.text();
        },

        async login() {
            this.loading = true;
            this.loginError = '';
            try {
                const data = await this.apiFetch('/api/auth/login', {
                    method: 'POST',
                    body: JSON.stringify(this.loginForm)
                });
                this.token = data.token;
                this.user = {
                    userId: data.userId,
                    username: data.username,
                    fullName: data.fullName,
                    role: data.role,
                    allowedAgeLevels: data.allowedAgeLevels || []
                };
                localStorage.setItem('att_token', this.token);
                localStorage.setItem('att_user', JSON.stringify(this.user));

                this.selectedAge = this.user.allowedAgeLevels.length === 1
                    ? this.user.allowedAgeLevels[0]
                    : 'ALL';

                await this.loadWeekDashboard();
            } catch (err) {
                this.loginError = err.message;
            } finally {
                this.loading = false;
            }
        },

        logout() {
            this.token = '';
            this.user = null;
            localStorage.removeItem('att_token');
            localStorage.removeItem('att_user');
        },

        async loadWeekDashboard() {
            try {
                this.weekData = await this.apiFetch('/api/attendance/active-week');
            } catch (err) {
                this.notify(err.message, 'error');
            }
        },

        filteredStudents() {
            const q = this.searchQuery.trim().toLowerCase();
            return (this.weekData.students || []).filter(s => {
                const ageMatch = this.selectedAge === 'ALL' || s.ageLevel === this.selectedAge;
                const textMatch = !q ||
                    s.childName.toLowerCase().includes(q) ||
                    s.parentName.toLowerCase().includes(q) ||
                    s.churchName.toLowerCase().includes(q) ||
                    s.parentContact.toLowerCase().includes(q);
                return ageMatch && textMatch;
            });
        },

        dailyPresentCount(day) {
            return this.filteredStudents().filter(s => s.days?.[day] === 'PRESENT').length;
        },

        async toggleDay(student, day) {
            const previous = student.days[day];
            const nextStatus = previous === 'PRESENT' ? 'ABSENT' : 'PRESENT';

            // Optimistic UI update
            student.days[day] = nextStatus;
            student.daysPresentCount = this.daysList.filter(d => student.days[d] === 'PRESENT').length;

            try {
                await this.apiFetch('/api/attendance/toggle', {
                    method: 'POST',
                    body: JSON.stringify({
                        weekId: this.weekData.weekId,
                        studentId: student.studentId,
                        dayOfWeek: day,
                        status: nextStatus
                    })
                });
            } catch (err) {
                // Revert on failure
                student.days[day] = previous;
                student.daysPresentCount = this.daysList.filter(d => student.days[d] === 'PRESENT').length;
                this.notify(err.message, 'error');
            }
        },

        openAddStudentModal() {
            this.editingStudentId = null;
            this.studentForm = {
                childName: '', parentName: '', parentContact: '',
                member: 'true', churchName: 'Nairobi Central SDA', ageLevel: '6-7', tshirtSize: 'M'
            };
            this.modals.addStudent = true;
        },

        openEditStudentModal(student) {
            this.editingStudentId = student.studentId;
            this.studentForm = {
                childName: student.childName,
                parentName: student.parentName,
                parentContact: student.parentContact,
                member: student.member ? 'true' : 'false',
                churchName: student.churchName,
                ageLevel: student.ageLevel,
                tshirtSize: student.tshirtSize
            };
            this.modals.addStudent = true;
        },

        onMemberChange() {
            const isMember = String(this.studentForm.member) === 'true';
            if (isMember && !this.studentForm.churchName) {
                this.studentForm.churchName = 'Nairobi Central SDA';
            } else if (!isMember && this.studentForm.churchName === 'Nairobi Central SDA') {
                this.studentForm.churchName = '';
            }
        },

        async submitStudentForm() {
            try {
                const payload = {
                    ...this.studentForm,
                    member: String(this.studentForm.member) === 'true'
                };
                const isEdit = Boolean(this.editingStudentId);
                const url = isEdit
                    ? `/api/admin/students/${this.editingStudentId}`
                    : '/api/admin/students';

                await this.apiFetch(url, {
                    method: isEdit ? 'PUT' : 'POST',
                    body: JSON.stringify(payload)
                });

                this.modals.addStudent = false;
                this.editingStudentId = null;
                this.notify(isEdit ? 'Student updated successfully' : 'Student registered successfully');
                await this.loadWeekDashboard();
            } catch (err) {
                this.notify(err.message, 'error');
            }
        },

        // Alias kept in case index.html still calls submitNewStudent()
        async submitNewStudent() {
            return this.submitStudentForm();
        },

        async submitCsvImport() {
            if (!this.csvFile) return;
            const formData = new FormData();
            formData.append('file', this.csvFile);
            formData.append('skipDuplicates', this.csvSkipDuplicates);

            try {
                this.csvResult = await this.apiFetch('/api/admin/students/import', {
                    method: 'POST',
                    body: formData
                });
                this.notify(`Imported ${this.csvResult.importedCount} students`);
                await this.loadWeekDashboard();
            } catch (err) {
                this.notify(err.message, 'error');
            }
        },

        async downloadCsvTemplate() {
            try {
                const csv = await this.apiFetch('/api/admin/students/import-template');
                this.triggerDownload(csv, 'students_import_template.csv');
            } catch (err) {
                this.notify(err.message, 'error');
            }
        },

        async loadTshirtSummary() {
            try {
                const params = new URLSearchParams();
                if (this.weekData.weekId) params.set('weekId', this.weekData.weekId);
                if (Number(this.tshirtFilterDays) > 0) params.set('minDaysPresent', this.tshirtFilterDays);
                this.tshirtSummary = await this.apiFetch(`/api/admin/reports/tshirts?${params.toString()}`);
            } catch (err) {
                this.notify(err.message, 'error');
            }
        },

        async downloadTshirtCsv() {
            try {
                const params = new URLSearchParams();
                if (this.weekData.weekId) params.set('weekId', this.weekData.weekId);
                if (Number(this.tshirtFilterDays) > 0) params.set('minDaysPresent', this.tshirtFilterDays);
                const csv = await this.apiFetch(`/api/admin/reports/tshirts/export?${params.toString()}`);
                this.triggerDownload(csv, 'tshirt_order_summary.csv');
            } catch (err) {
                this.notify(err.message, 'error');
            }
        },

        async loadUsersMatrix() {
            try {
                this.usersMatrix = await this.apiFetch('/api/admin/users');
            } catch (err) {
                this.notify(err.message, 'error');
            }
        },

        toggleMatrixCheckbox(u, age) {
            const idx = u.allowedAgeLevels.indexOf(age);
            if (idx >= 0) {
                u.allowedAgeLevels.splice(idx, 1);
            } else {
                u.allowedAgeLevels.push(age);
            }
        },

        async saveUserMatrix(u) {
            try {
                await this.apiFetch(`/api/admin/users/${u.userId}/matrix`, {
                    method: 'PUT',
                    body: JSON.stringify({
                        allowedAgeLevels: u.allowedAgeLevels,
                        active: u.active
                    })
                });
                this.notify(`Updated access matrix for ${u.username}`);
            } catch (err) {
                this.notify(err.message, 'error');
            }
        },

        async submitCreateUser() {
            if (this.newUserForm.role === 'TEACHER' && this.newUserForm.allowedAgeLevels.length === 0) {
                this.notify('Select at least one age group for a Teacher', 'error');
                return;
            }
            try {
                await this.apiFetch('/api/admin/users', {
                    method: 'POST',
                    body: JSON.stringify(this.newUserForm)
                });
                this.modals.createUser = false;
                this.newUserForm = {
                    fullName: '',
                    username: '',
                    password: '',
                    role: 'TEACHER',
                    allowedAgeLevels: []
                };
                this.notify('Staff user created');
                await this.loadUsersMatrix();
            } catch (err) {
                this.notify(err.message, 'error');
            }
        },

        weekRangeLabel() {
            const mon = this.weekData?.dayDates?.MON;
            const fri = this.weekData?.dayDates?.FRI;
            return (mon && fri) ? `${mon} to ${fri}` : 'Monday – Friday';
        },

        shortDate(isoDate) {
            if (!isoDate) return '';
            const [, m, d] = isoDate.split('-');
            return `${d}/${m}`;
        },

        triggerDownload(content, filename) {
            const blob = new Blob([content], { type: 'text/csv;charset=utf-8;' });
            const link = document.createElement('a');
            link.href = URL.createObjectURL(blob);
            link.download = filename;
            link.click();
            URL.revokeObjectURL(link.href);
        }
    };
}
