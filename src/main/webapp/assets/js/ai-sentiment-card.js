/**
 * Shared renderer untuk Kartu Ringkasan Sentimen Ulasan Siswa (FR-005 #4)
 * dan quick-tester sentimen pada dashboard pengajar & halaman Analitik AI/DS.
 */
(function (global) {
    'use strict';

    function el(tag, className, text) {
        var node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined && text !== null) node.textContent = text;
        return node;
    }

    function renderStars(rating) {
        var val = Math.max(0, Math.min(5, Number(rating) || 0));
        var full = Math.round(val);
        var out = '';
        for (var i = 0; i < 5; i++) {
            out += i < full ? '\u2605' : '\u2606';
        }
        return out;
    }

    function initSentimentCard(opts) {
        var container = document.getElementById(opts.containerId);
        if (!container) return;

        var refreshBtn = opts.refreshBtnId ? document.getElementById(opts.refreshBtnId) : null;
        var testForm = opts.testFormId ? document.getElementById(opts.testFormId) : null;
        var testInput = opts.testInputId ? document.getElementById(opts.testInputId) : null;
        var testResult = opts.testResultId ? document.getElementById(opts.testResultId) : null;

        async function loadSummary() {
            container.innerHTML = '';
            var loading = el('div', 'text-center py-4 text-muted');
            var spinner = el('div', 'spinner-border spinner-border-sm text-primary me-2');
            spinner.setAttribute('role', 'status');
            loading.appendChild(spinner);
            loading.appendChild(document.createTextNode('Memuat ringkasan sentimen ulasan siswa...'));
            container.appendChild(loading);

            try {
                var res = await fetch(opts.baseUrl + '?action=sentimentSummary', {
                    method: 'GET',
                    headers: { 'Accept': 'application/json' }
                });
                if (!res.ok) throw new Error('HTTP ' + res.status);
                var data = await res.json();
                renderSummary(container, data);
            } catch (err) {
                container.innerHTML = '';
                var alert = el('div', 'alert alert-warning mb-0 small text-break');
                alert.textContent = 'Ringkasan sentimen belum dapat dimuat saat ini. Coba muat ulang beberapa saat lagi.';
                container.appendChild(alert);
            }
        }

        function renderSummary(target, data) {
            target.innerHTML = '';

            var sourceBadgeText = 'Menunggu student_feedbacks';
            var sourceBadgeCls = 'bg-secondary';
            if (data.source === 'student_feedbacks') {
                sourceBadgeText = 'Sumber: student_feedbacks';
                sourceBadgeCls = 'bg-success';
            } else if (data.source === 'testimonials') {
                sourceBadgeText = 'Sumber: Ulasan Testimoni (Fallback)';
                sourceBadgeCls = 'bg-info text-dark';
            }

            var topBar = el('div', 'd-flex flex-wrap justify-content-between align-items-center gap-2 mb-3');
            var leftMeta = el('div', 'small text-muted');
            leftMeta.textContent = data.aiClassified
                ? 'Klasifikasi AI aktif (positif / negatif)'
                : (data.fallback ? 'AI offline — estimasi sementara dari rating bintang' : 'Siap menerima ulasan siswa');
            var badge = el('span', 'badge ' + sourceBadgeCls, sourceBadgeText);
            topBar.appendChild(leftMeta);
            topBar.appendChild(badge);
            target.appendChild(topBar);

            if (!data.hasData || !data.total) {
                var empty = el('div', 'text-center py-3 px-2 bg-light rounded');
                var icon = el('i', 'bi bi-chat-heart fs-2 text-muted d-block mb-2');
                var msg = el('p', 'mb-1 fw-semibold text-muted', 'Belum ada data ulasan siswa.');
                var sub = el('small', 'text-muted d-block', data.message || 'Ulasan bintang 1–5 akan otomatis dirangkum di sini.');
                empty.appendChild(icon);
                empty.appendChild(msg);
                empty.appendChild(sub);
                target.appendChild(empty);
                return;
            }

            // Metrics row
            var row = el('div', 'row g-3 mb-3');

            var col1 = el('div', 'col-sm-4');
            var box1 = el('div', 'p-3 rounded bg-light text-center h-100');
            box1.appendChild(el('div', 'small text-muted fw-semibold', 'Rata-rata Bintang'));
            box1.appendChild(el('div', 'fs-4 fw-bold text-warning mt-1', Number(data.avgRating || 0).toFixed(2) + ' / 5'));
            box1.appendChild(el('div', 'text-warning small', renderStars(data.avgRating)));
            col1.appendChild(box1);

            var col2 = el('div', 'col-sm-4');
            var box2 = el('div', 'p-3 rounded bg-success bg-opacity-10 text-center h-100');
            box2.appendChild(el('div', 'small text-success fw-semibold', 'Sentimen Positif'));
            box2.appendChild(el('div', 'fs-4 fw-bold text-success mt-1', (data.positifPercent || 0) + '%'));
            box2.appendChild(el('div', 'small text-muted', (data.positif || 0) + ' dari ' + data.total + ' ulasan'));
            col2.appendChild(box2);

            var col3 = el('div', 'col-sm-4');
            var box3 = el('div', 'p-3 rounded bg-danger bg-opacity-10 text-center h-100');
            box3.appendChild(el('div', 'small text-danger fw-semibold', 'Sentimen Negatif'));
            box3.appendChild(el('div', 'fs-4 fw-bold text-danger mt-1', (data.negatifPercent || 0) + '%'));
            box3.appendChild(el('div', 'small text-muted', (data.negatif || 0) + ' dari ' + data.total + ' ulasan'));
            col3.appendChild(box3);

            row.appendChild(col1);
            row.appendChild(col2);
            row.appendChild(col3);
            target.appendChild(row);

            // Split bar
            var progress = el('div', 'progress mb-3');
            progress.style.height = '12px';
            var posBar = el('div', 'progress-bar bg-success');
            posBar.style.width = (data.positifPercent || 0) + '%';
            posBar.setAttribute('aria-label', 'Positif ' + (data.positifPercent || 0) + '%');
            var negBar = el('div', 'progress-bar bg-danger');
            negBar.style.width = (data.negatifPercent || 0) + '%';
            negBar.setAttribute('aria-label', 'Negatif ' + (data.negatifPercent || 0) + '%');
            progress.appendChild(posBar);
            progress.appendChild(negBar);
            target.appendChild(progress);

            // Recent feedback list
            if (Array.isArray(data.recent) && data.recent.length > 0) {
                var listTitle = el('div', 'small fw-semibold text-muted mb-2', 'Ulasan Terbaru');
                target.appendChild(listTitle);
                var list = el('div', 'list-group list-group-flush');
                data.recent.slice(0, 4).forEach(function (item) {
                    var li = el('div', 'list-group-item px-0 py-2');
                    var head = el('div', 'd-flex justify-content-between align-items-center gap-2 mb-1');
                    var who = el('span', 'fw-semibold small', (item.author || 'Siswa') + ' · ' + renderStars(item.rating));
                    var isPos = item.label === 'positif';
                    var lBadge = el('span', 'badge ' + (isPos ? 'bg-success' : 'bg-danger'),
                        isPos ? 'Positif' : 'Negatif');
                    head.appendChild(who);
                    head.appendChild(lBadge);
                    var bodyTxt = el('div', 'small text-secondary text-break', item.text || '-');
                    li.appendChild(head);
                    li.appendChild(bodyTxt);
                    list.appendChild(li);
                });
                target.appendChild(list);
            }
        }

        if (refreshBtn) {
            refreshBtn.addEventListener('click', loadSummary);
        }

        if (testForm && testInput && testResult) {
            testForm.addEventListener('submit', async function (e) {
                e.preventDefault();
                var text = (testInput.value || '').trim();
                if (!text) return;

                testResult.innerHTML = '';
                testResult.appendChild(el('span', 'small text-muted', 'Menganalisis sentimen...'));

                var body = new URLSearchParams({
                    action: 'sentiment',
                    texts: text,
                    csrfToken: opts.csrfToken || ''
                });

                try {
                    var res = await fetch(opts.baseUrl, {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded',
                            'X-CSRF-Token': opts.csrfToken || ''
                        },
                        body: body.toString()
                    });
                    var data = await res.json();
                    testResult.innerHTML = '';
                    if (data.available === false || !Array.isArray(data.results) || !data.results.length) {
                        testResult.appendChild(el('span', 'badge bg-secondary', 'AI tidak terjangkau (fallback)'));
                        return;
                    }
                    var item = data.results[0];
                    var isPos = item.label === 'positif';
                    var conf = Math.round((item.confidence || 0) * 100);
                    var badge = el('span', 'badge ' + (isPos ? 'bg-success' : 'bg-danger'),
                        'Prediksi: ' + (item.label || '-') + ' (' + conf + '%)');
                    testResult.appendChild(badge);
                } catch (err) {
                    testResult.innerHTML = '';
                    testResult.appendChild(el('span', 'text-danger small', 'Gagal memanggil endpoint sentimen.'));
                }
            });
        }

        loadSummary();
        return { reload: loadSummary };
    }

    /**
     * Render negative student reviews that require follow-up with safe DOM updates.
     */
    function initNegativeFeedbackCard(opts) {
        var container = document.getElementById(opts.containerId);
        if (!container) return;

        var refreshBtn = opts.refreshBtnId ? document.getElementById(opts.refreshBtnId) : null;
        var limit = Math.max(1, Number(opts.limit || 5));
        var currentOffset = 0;

        async function loadNegative(offsetVal) {
            currentOffset = Math.max(0, Number(offsetVal || 0));
            container.innerHTML = '';
            var loading = el('div', 'text-center py-4 text-muted');
            var spinner = el('div', 'spinner-border spinner-border-sm text-danger me-2');
            spinner.setAttribute('role', 'status');
            loading.appendChild(spinner);
            loading.appendChild(document.createTextNode('Memuat ulasan negatif untuk ditindaklanjuti...'));
            container.appendChild(loading);

            try {
                var url = opts.baseUrl + '?action=negativeFeedback&limit=' + limit + '&offset=' + currentOffset;
                var res = await fetch(url, {
                    method: 'GET',
                    headers: { 'Accept': 'application/json' }
                });
                if (!res.ok) throw new Error('HTTP ' + res.status);
                var data = await res.json();
                renderNegative(data);
            } catch (err) {
                container.innerHTML = '';
                var alert = el('div', 'alert alert-warning mb-0 small text-break');
                alert.textContent = 'Daftar tindak lanjut ulasan negatif belum dapat dimuat saat ini.';
                container.appendChild(alert);
            }
        }

        function renderNegative(data) {
            container.innerHTML = '';
            var items = Array.isArray(data.items) ? data.items : [];
            var total = Number(data.total || items.length || 0);

            if (!items.length) {
                var empty = el('div', 'text-center py-3 px-2 bg-light rounded');
                empty.appendChild(el('i', 'bi bi-check-circle fs-2 text-success d-block mb-2'));
                empty.appendChild(el('p', 'mb-1 fw-semibold', 'Tidak ada ulasan negatif yang perlu ditindaklanjuti.'));
                empty.appendChild(el('small', 'text-muted', data.message || 'Semua ulasan terbaru dalam kondisi baik.'));
                container.appendChild(empty);
                return;
            }

            var wrap = el('div', 'table-responsive');
            var table = el('table', 'table table-hover align-middle mb-2');
            var thead = document.createElement('thead');
            var hr = document.createElement('tr');
            ['Siswa', 'Rating', 'Keluhan / Ulasan', 'Tanggal', 'Status'].forEach(function (label) {
                hr.appendChild(el('th', null, label));
            });
            thead.appendChild(hr);
            table.appendChild(thead);

            var tbody = document.createElement('tbody');
            items.forEach(function (item) {
                var tr = document.createElement('tr');
                tr.appendChild(el('td', 'fw-semibold small', item.author || item.studentName || 'Siswa'));
                var tdStar = el('td', 'text-warning small text-nowrap', renderStars(item.rating));
                tr.appendChild(tdStar);
                tr.appendChild(el('td', 'small text-break', item.text || item.feedbackText || '-'));
                var dateVal = item.createdAt || item.created_at || '-';
                if (typeof dateVal === 'string' && dateVal.length > 16) dateVal = dateVal.slice(0, 16);
                tr.appendChild(el('td', 'small text-muted text-nowrap', dateVal));
                var tdStatus = document.createElement('td');
                tdStatus.appendChild(el('span', 'badge bg-danger', 'Perlu Ditindaklanjuti'));
                tr.appendChild(tdStatus);
                tbody.appendChild(tr);
            });
            table.appendChild(tbody);
            wrap.appendChild(table);
            container.appendChild(wrap);

            // Render pagination bar when multiple pages exist.
            var pager = el('div', 'd-flex justify-content-between align-items-center pt-1');
            var countInfo = el('small', 'text-muted',
                'Menampilkan ' + (currentOffset + 1) + '–' + (currentOffset + items.length) + ' dari ' + total + ' ulasan negatif');
            pager.appendChild(countInfo);

            if (currentOffset > 0 || data.hasMore) {
                var btnGroup = el('div', 'btn-group btn-group-sm');
                var prevBtn = el('button', 'btn btn-outline-secondary', 'Sebelumnya');
                prevBtn.type = 'button';
                prevBtn.disabled = currentOffset <= 0;
                prevBtn.addEventListener('click', function () {
                    loadNegative(Math.max(0, currentOffset - limit));
                });
                var nextBtn = el('button', 'btn btn-outline-primary', 'Berikutnya');
                nextBtn.type = 'button';
                nextBtn.disabled = !data.hasMore;
                nextBtn.addEventListener('click', function () {
                    loadNegative(currentOffset + limit);
                });
                btnGroup.appendChild(prevBtn);
                btnGroup.appendChild(nextBtn);
                pager.appendChild(btnGroup);
            }
            container.appendChild(pager);
        }

        if (refreshBtn) {
            refreshBtn.addEventListener('click', function () { loadNegative(currentOffset); });
        }

        loadNegative(0);
        return { reload: function () { loadNegative(currentOffset); } };
    }

    global.ExatuySentimentCard = {
        init: initSentimentCard,
        initNegativeFeedbackCard: initNegativeFeedbackCard
    };
})(window);
