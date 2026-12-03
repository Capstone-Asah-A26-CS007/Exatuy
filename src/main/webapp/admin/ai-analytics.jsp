<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.examora.model.User" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%
    User currentUser = (User) session.getAttribute("user");
    if (currentUser == null || !currentUser.isAdmin()) {
        response.sendRedirect("../LoginServlet");
        return;
    }

    String aiCsrfToken = (String) session.getAttribute("csrfToken");
    if (aiCsrfToken == null) {
        aiCsrfToken = java.util.UUID.randomUUID().toString();
        session.setAttribute("csrfToken", aiCsrfToken);
    }
%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Analitik AI &amp; Data Science - Exatuy</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css" rel="stylesheet">
    <link href="../assets/css/style.css" rel="stylesheet">
    <link href="../assets/css/handdrawn.css" rel="stylesheet">
    <link rel="icon" type="image/svg+xml" href="../assets/img/favicon.svg?v=3">
    <script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
    <style>
        .ds-chart-wrap {
            position: relative;
            min-height: 260px;
        }
    </style>
</head>
<body>
    <%@ include file="sidebar.jsp" %>

    <main id="main-content" class="main-content">
        <!-- Header -->
        <div class="d-flex justify-content-between align-items-start flex-wrap gap-3 mb-4">
            <div>
                <h1 class="h3 mb-1">
                    <i class="bi bi-cpu me-2 text-primary"></i>Analitik AI &amp; Data Science
                </h1>
                <nav aria-label="breadcrumb">
                    <ol class="breadcrumb mb-0">
                        <li class="breadcrumb-item"><a href="../AdminServlet?action=dashboard">Dashboard</a></li>
                        <li class="breadcrumb-item active">Analitik AI &amp; DS</li>
                    </ol>
                </nav>
            </div>
            <div class="d-flex flex-wrap gap-2 align-items-center">
                <label for="gradeFilter" class="visually-hidden">Filter Jenjang</label>
                <select id="gradeFilter" class="form-select form-select-sm" style="width: auto;">
                    <option value="">Semua Jenjang</option>
                    <option value="SD-4">SD-4</option>
                    <option value="SD-5">SD-5</option>
                    <option value="SD-6">SD-6</option>
                    <option value="SMP-7">SMP-7</option>
                    <option value="SMP-8">SMP-8</option>
                    <option value="SMP-9">SMP-9</option>
                </select>
                <label for="topNFilter" class="visually-hidden">Batas Siswa</label>
                <select id="topNFilter" class="form-select form-select-sm" style="width: auto;">
                    <option value="10">Top 10</option>
                    <option value="20" selected>Top 20</option>
                    <option value="50">Top 50</option>
                </select>
                <button type="button" class="btn btn-sm btn-primary" id="reloadDsBtn">
                    <i class="bi bi-arrow-clockwise me-1"></i>Muat Ulang
                </button>
            </div>
        </div>

        <!-- Notice Data Dummy & Keterbatasan (FR-006) -->
        <div class="alert alert-warning d-flex align-items-start gap-2 mb-4 text-break" id="dummyNotice" style="display:none; word-break: break-word;">
            <i class="bi bi-info-circle-fill fs-5 flex-shrink-0"></i>
            <div>
                <div class="fw-bold">
                    Label Data Sintetis (<span class="badge bg-dark">dummy_data = true</span>)
                </div>
                <div class="small" id="dummyNoticeText">
                    Dataset default merupakan data simulasi 50 profil siswa untuk demonstrasi model.
                </div>
            </div>
        </div>

        <div class="alert alert-danger text-break mb-4" id="dsErrorAlert" style="display:none; word-break: break-word;"></div>

        <!-- KPI Row -->
        <div class="row g-3 mb-4">
            <div class="col-6 col-lg-3">
                <div class="card stat-card bg-primary text-white h-100">
                    <div class="card-body">
                        <div class="small opacity-75">Total Siswa Dataset</div>
                        <h2 class="stat-value mb-0" id="kpiTotalStudents">-</h2>
                    </div>
                </div>
            </div>
            <div class="col-6 col-lg-3">
                <div class="card stat-card bg-danger text-white h-100">
                    <div class="card-body">
                        <div class="small opacity-75">Siswa Berisiko Remedial</div>
                        <h2 class="stat-value mb-0" id="kpiAtRisk">-</h2>
                        <small class="opacity-75" id="kpiAtRiskPct"></small>
                    </div>
                </div>
            </div>
            <div class="col-6 col-lg-3">
                <div class="card stat-card bg-success text-white h-100">
                    <div class="card-body">
                        <div class="small opacity-75">Model Terbaik (CV)</div>
                        <h5 class="fw-bold mb-0 text-white" id="kpiBestModel">-</h5>
                        <small class="opacity-75" id="kpiBestScore"></small>
                    </div>
                </div>
            </div>
            <div class="col-6 col-lg-3">
                <div class="card stat-card bg-info text-white h-100">
                    <div class="card-body">
                        <div class="small opacity-75">Dampak Feature Engineering</div>
                        <h3 class="stat-value mb-0" id="kpiFeDelta">-</h3>
                        <small class="opacity-75" id="kpiKkm">KKM: 70</small>
                    </div>
                </div>
            </div>
        </div>

        <!-- Grafik Topik Tersulit & Rekomendasi -->
        <div class="row g-4 mb-4">
            <div class="col-lg-7">
                <div class="card h-100">
                    <div class="card-header d-flex justify-content-between align-items-center">
                        <h5 class="mb-0"><i class="bi bi-bar-chart-fill me-2 text-danger"></i>Topik Tersulit (% Kesalahan)</h5>
                        <span class="small text-muted">GET /api/ds/analytics</span>
                    </div>
                    <div class="card-body">
                        <div class="ds-chart-wrap mb-3">
                            <canvas id="hardestTopicsChart"></canvas>
                        </div>
                        <div class="table-responsive">
                            <table class="table table-sm table-hover mb-0">
                                <thead>
                                    <tr>
                                        <th>Topik</th>
                                        <th>Kelompok</th>
                                        <th class="text-center">Rata-rata Error</th>
                                        <th class="text-center">Siswa Error &ge; 60%</th>
                                    </tr>
                                </thead>
                                <tbody id="hardestTopicsTableBody">
                                    <tr><td colspan="4" class="text-center text-muted py-3">Memuat data...</td></tr>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>
            </div>

            <div class="col-lg-5">
                <div class="card h-100">
                    <div class="card-header">
                        <h5 class="mb-0"><i class="bi bi-lightbulb-fill me-2 text-warning"></i>Rekomendasi Tindakan Belajar</h5>
                    </div>
                    <div class="card-body">
                        <ul class="list-group list-group-flush mb-3" id="recommendationsList">
                            <li class="list-group-item text-muted">Memuat rekomendasi...</li>
                        </ul>

                        <h6 class="fw-bold mt-3 mb-2">Perbandingan Model (LR vs RF)</h6>
                        <div class="table-responsive">
                            <table class="table table-sm table-bordered mb-0 small">
                                <thead class="table-light">
                                    <tr>
                                        <th>Model</th>
                                        <th>Fitur</th>
                                        <th class="text-center">F1</th>
                                        <th class="text-center">ROC-AUC</th>
                                    </tr>
                                </thead>
                                <tbody id="modelComparisonBody">
                                    <tr><td colspan="4" class="text-center text-muted">Memuat...</td></tr>
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <!-- Tabel Siswa Berisiko Remedial -->
        <div class="card mb-4">
            <div class="card-header d-flex justify-content-between align-items-center flex-wrap gap-2">
                <h5 class="mb-0"><i class="bi bi-exclamation-triangle-fill me-2 text-danger"></i>Daftar Siswa Berisiko Remedial</h5>
                <div class="form-check form-switch mb-0">
                    <input class="form-check-input" type="checkbox" id="onlyAtRiskToggle">
                    <label class="form-check-label small" for="onlyAtRiskToggle">Tampilkan hanya berisiko (at_risk)</label>
                </div>
            </div>
            <div class="card-body p-0">
                <div class="table-responsive">
                    <table class="table table-hover align-middle mb-0">
                        <thead class="table-light">
                            <tr>
                                <th>#</th>
                                <th>Siswa (Anonim)</th>
                                <th>Jenjang</th>
                                <th style="min-width:170px;">Skor Risiko</th>
                                <th class="text-center">Prediksi</th>
                                <th>Faktor Risiko</th>
                            </tr>
                        </thead>
                        <tbody id="atRiskTableBody">
                            <tr><td colspan="6" class="text-center text-muted py-4">Memuat prediksi siswa...</td></tr>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>

        <!-- Unggah CSV/JSON Analitik & Ringkasan Sentimen -->
        <div class="row g-4">
            <!-- Form Unggah CSV/JSON Analitik -->
            <div class="col-lg-6">
                <div class="card h-100">
                    <div class="card-header d-flex justify-content-between align-items-center flex-wrap gap-2">
                        <h5 class="mb-0"><i class="bi bi-cloud-upload me-2 text-primary"></i>Unggah Dataset Analitik (CSV / JSON)</h5>
                        <button type="button" class="btn btn-sm btn-outline-secondary" id="downloadSampleCsvBtn">
                            <i class="bi bi-download me-1"></i>Contoh CSV
                        </button>
                    </div>
                    <div class="card-body">
                        <p class="small text-muted mb-2">
                            Perbarui dataset analitik DS sesuai Data Dictionary:
                            <code>student_id</code>, <code>grade_level</code>, <code>attendance_rate</code> (0–1),
                            <code>avg_time_per_question</code>, <code>topic_error_rate</code> (0–1),
                            <code>completed_exams</code>, <code>avg_score</code> (0–100).
                        </p>
                        <form id="dsUploadForm" enctype="multipart/form-data">
                            <div class="mb-3">
                                <label for="datasetFile" class="form-label fw-semibold">Pilih Berkas CSV atau JSON (Maks. 5 MB)</label>
                                <input class="form-control" type="file" id="datasetFile" name="datasetFile"
                                       accept=".csv,.json,text/csv,application/json" required>
                            </div>
                            <button type="submit" class="btn btn-primary" id="dsUploadBtn">
                                <i class="bi bi-upload me-1"></i>Validasi &amp; Unggah Dataset
                            </button>
                        </form>
                        <div id="dsUploadFeedback" class="mt-3"></div>
                    </div>
                </div>
            </div>

            <!-- Kartu Ringkasan Sentimen -->
            <div class="col-lg-6">
                <div class="card h-100">
                    <div class="card-header d-flex justify-content-between align-items-center">
                        <h5 class="mb-0"><i class="bi bi-emoji-smile me-2 text-success"></i>Ringkasan Sentimen Ulasan</h5>
                        <button type="button" class="btn btn-sm btn-outline-secondary" id="aiPageSentimentRefresh" aria-label="Muat ulang ringkasan sentimen">
                            <i class="bi bi-arrow-clockwise"></i>
                        </button>
                    </div>
                    <div class="card-body">
                        <div id="aiPageSentimentBody"></div>
                        <hr class="my-3">
                        <form id="aiPageSentimentTestForm" class="d-flex flex-wrap gap-2 align-items-center">
                            <label for="aiPageSentimentTestInput" class="visually-hidden">Uji kalimat sentimen</label>
                            <input type="text" class="form-control form-control-sm flex-grow-1" id="aiPageSentimentTestInput"
                                   maxlength="400" placeholder="Uji klasifikasi sentimen teks ulasan...">
                            <button type="submit" class="btn btn-sm btn-primary">
                                <i class="bi bi-magic me-1"></i>Uji Sentimen
                            </button>
                            <div id="aiPageSentimentTestResult" class="w-100"></div>
                        </form>
                    </div>
                </div>
            </div>
        </div>
    </main>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
    <script src="../assets/js/ai-sentiment-card.js"></script>
    <script>
        (function () {
            var csrfToken = '<%= aiCsrfToken %>';
            var gradeFilter = document.getElementById('gradeFilter');
            var topNFilter = document.getElementById('topNFilter');
            var reloadBtn = document.getElementById('reloadDsBtn');
            var onlyAtRiskToggle = document.getElementById('onlyAtRiskToggle');
            var topicsChart = null;
            var lastAtRiskRows = [];

            function el(tag, className, text) {
                var n = document.createElement(tag);
                if (className) n.className = className;
                if (text !== undefined && text !== null) n.textContent = text;
                return n;
            }

            async function loadAnalytics() {
                var errEl = document.getElementById('dsErrorAlert');
                errEl.style.display = 'none';

                var params = new URLSearchParams({
                    action: 'analytics',
                    topN: topNFilter.value || '20'
                });
                if (gradeFilter.value) {
                    params.append('gradeLevel', gradeFilter.value);
                }

                try {
                    var res = await fetch('../AiServlet?' + params.toString(), {
                        headers: { 'Accept': 'application/json' }
                    });
                    var data = await res.json();
                    if (data.available === false) {
                        errEl.textContent = data.message || 'Layanan DS belum dapat dihubungi.';
                        errEl.style.display = 'block';
                    }
                    renderAnalytics(data);
                } catch (err) {
                    errEl.textContent = 'Gagal memuat data analitik DS. Coba muat ulang halaman.';
                    errEl.style.display = 'block';
                }
            }

            function renderAnalytics(data) {
                var kpi = data.kpi || {};
                var notice = document.getElementById('dummyNotice');
                var noticeText = document.getElementById('dummyNoticeText');
                if (data.dummy_data) {
                    notice.style.display = 'flex';
                    if (kpi.keterbatasan) {
                        noticeText.textContent = kpi.keterbatasan;
                    }
                } else {
                    notice.style.display = 'none';
                }

                document.getElementById('kpiTotalStudents').textContent =
                    kpi.total_siswa !== undefined ? kpi.total_siswa : '-';
                document.getElementById('kpiAtRisk').textContent =
                    kpi.siswa_berisiko !== undefined ? kpi.siswa_berisiko : '-';
                document.getElementById('kpiAtRiskPct').textContent =
                    kpi.persentase_berisiko !== undefined
                        ? (kpi.persentase_berisiko + '% dari ' + (kpi.siswa_difilter || 0) + ' siswa')
                        : '';

                var best = kpi.model_terbaik || {};
                document.getElementById('kpiBestModel').textContent =
                    best.model ? (best.model + ' (' + (best.features || 'raw') + ')') : '-';
                document.getElementById('kpiBestScore').textContent =
                    best.f1 !== undefined ? ('F1 ' + best.f1 + ' · AUC ' + (best.roc_auc || '-')) : '';

                var fe = kpi.dampak_feature_engineering || {};
                if (fe.delta_f1 !== undefined) {
                    var sign = Number(fe.delta_f1) >= 0 ? '+' : '';
                    document.getElementById('kpiFeDelta').textContent = sign + fe.delta_f1 + ' F1';
                } else {
                    document.getElementById('kpiFeDelta').textContent = '-';
                }
                if (kpi.kkm !== undefined) {
                    document.getElementById('kpiKkm').textContent = 'KKM: ' + kpi.kkm;
                }

                renderHardestTopics(Array.isArray(data.hardest_topics) ? data.hardest_topics : []);
                lastAtRiskRows = Array.isArray(data.at_risk_students) ? data.at_risk_students : [];
                renderAtRiskTable();
                renderRecommendations(Array.isArray(data.recommendations) ? data.recommendations : []);
                renderModelComparison(Array.isArray(data.model_comparison) ? data.model_comparison : []);
            }

            function renderHardestTopics(topics) {
                var tbody = document.getElementById('hardestTopicsTableBody');
                tbody.innerHTML = '';
                if (!topics.length) {
                    var tr = el('tr');
                    var td = el('td', 'text-center text-muted py-3', 'Belum ada data topik.');
                    td.colSpan = 4;
                    tr.appendChild(td);
                    tbody.appendChild(tr);
                } else {
                    topics.forEach(function (t) {
                        var tr = el('tr');
                        tr.appendChild(el('td', 'fw-semibold text-capitalize', (t.topic || '-').replace(/_/g, ' ')));
                        tr.appendChild(el('td', '', t.kelompok || '-'));
                        var errPct = (Number(t.rata_rata_error || 0) * 100).toFixed(1) + '%';
                        var tdErr = el('td', 'text-center');
                        tdErr.appendChild(el('span', 'badge bg-danger', errPct));
                        tr.appendChild(tdErr);
                        tr.appendChild(el('td', 'text-center', String(t.siswa_error_tinggi || 0) + ' siswa'));
                        tbody.appendChild(tr);
                    });
                }

                var canvas = document.getElementById('hardestTopicsChart');
                if (!canvas || typeof Chart === 'undefined') return;
                if (topicsChart) {
                    topicsChart.destroy();
                    topicsChart = null;
                }
                if (!topics.length) return;

                var labels = topics.map(function (t) {
                    return (t.topic || '-').replace(/_/g, ' ') + ' (' + (t.kelompok || '') + ')';
                });
                var values = topics.map(function (t) {
                    return Math.round((Number(t.rata_rata_error || 0) * 1000)) / 10;
                });

                topicsChart = new Chart(canvas.getContext('2d'), {
                    type: 'bar',
                    data: {
                        labels: labels,
                        datasets: [{
                            label: 'Rata-rata Error (%)',
                            data: values,
                            backgroundColor: ['#dc3545', '#fd7e14', '#ffc107', '#0d6efd'],
                            borderRadius: 6
                        }]
                    },
                    options: {
                        indexAxis: 'y',
                        responsive: true,
                        maintainAspectRatio: false,
                        plugins: {
                            legend: { display: false }
                        },
                        scales: {
                            x: {
                                min: 0,
                                max: 100,
                                ticks: {
                                    callback: function (v) { return v + '%'; }
                                }
                            }
                        }
                    }
                });
            }

            function renderAtRiskTable() {
                var tbody = document.getElementById('atRiskTableBody');
                tbody.innerHTML = '';
                var rows = onlyAtRiskToggle.checked
                    ? lastAtRiskRows.filter(function (s) { return s.predicted_label === 'at_risk'; })
                    : lastAtRiskRows;

                if (!rows.length) {
                    var tr = el('tr');
                    var td = el('td', 'text-center text-muted py-4', 'Tidak ada data siswa yang sesuai filter.');
                    td.colSpan = 6;
                    tr.appendChild(td);
                    tbody.appendChild(tr);
                    return;
                }

                rows.forEach(function (s, idx) {
                    var tr = el('tr');
                    tr.appendChild(el('td', 'text-muted', String(idx + 1)));
                    var sid = String(s.student_id || (idx + 1)).padStart(2, '0');
                    tr.appendChild(el('td', 'fw-semibold', 'Siswa ' + sid));
                    tr.appendChild(el('td', '', s.grade_level || '-'));

                    var riskPct = Math.round((Number(s.risk_score || 0) * 1000)) / 10;
                    var tdScore = el('td');
                    var wrap = el('div', 'd-flex align-items-center gap-2');
                    var prog = el('div', 'progress flex-grow-1');
                    prog.style.height = '8px';
                    var bar = el('div', 'progress-bar ' + (riskPct >= 50 ? 'bg-danger' : 'bg-success'));
                    bar.style.width = riskPct + '%';
                    prog.appendChild(bar);
                    wrap.appendChild(prog);
                    wrap.appendChild(el('small', 'fw-semibold', riskPct + '%'));
                    tdScore.appendChild(wrap);
                    tr.appendChild(tdScore);

                    var isRisk = s.predicted_label === 'at_risk';
                    var tdLabel = el('td', 'text-center');
                    tdLabel.appendChild(el('span', 'badge ' + (isRisk ? 'bg-danger' : 'bg-success'),
                        isRisk ? 'Berisiko Remedial' : 'Aman'));
                    tr.appendChild(tdLabel);

                    tr.appendChild(el('td', 'small text-secondary text-break', s.reason || '-'));
                    tbody.appendChild(tr);
                });
            }

            function renderRecommendations(recs) {
                var ul = document.getElementById('recommendationsList');
                ul.innerHTML = '';
                if (!recs.length) {
                    ul.appendChild(el('li', 'list-group-item text-muted', 'Belum ada rekomendasi.'));
                    return;
                }
                recs.forEach(function (r) {
                    var li = el('li', 'list-group-item small d-flex align-items-start gap-2 px-0');
                    li.appendChild(el('i', 'bi bi-check2-circle text-success mt-1'));
                    li.appendChild(el('span', 'text-break', r));
                    ul.appendChild(li);
                });
            }

            function renderModelComparison(rows) {
                var tbody = document.getElementById('modelComparisonBody');
                tbody.innerHTML = '';
                if (!rows.length) {
                    var tr = el('tr');
                    var td = el('td', 'text-center text-muted', 'Belum ada data.');
                    td.colSpan = 4;
                    tr.appendChild(td);
                    tbody.appendChild(tr);
                    return;
                }
                rows.forEach(function (m) {
                    var tr = el('tr');
                    tr.appendChild(el('td', 'fw-semibold', m.model || '-'));
                    tr.appendChild(el('td', '', m.features || '-'));
                    tr.appendChild(el('td', 'text-center', String(m.f1 !== undefined ? m.f1 : '-')));
                    tr.appendChild(el('td', 'text-center', String(m.roc_auc !== undefined ? m.roc_auc : '-')));
                    tbody.appendChild(tr);
                });
            }

            // Upload CSV/JSON Analitik
            var uploadForm = document.getElementById('dsUploadForm');
            var uploadFeedback = document.getElementById('dsUploadFeedback');
            var uploadBtn = document.getElementById('dsUploadBtn');

            uploadForm.addEventListener('submit', async function (e) {
                e.preventDefault();
                var fileInput = document.getElementById('datasetFile');
                if (!fileInput.files || !fileInput.files.length) return;
                var file = fileInput.files[0];

                var lower = file.name.toLowerCase();
                if (!lower.endsWith('.csv') && !lower.endsWith('.json')) {
                    showUploadFeedback('danger', 'Format berkas harus .csv atau .json.');
                    return;
                }
                if (file.size > 5 * 1024 * 1024) {
                    showUploadFeedback('danger', 'Ukuran berkas melebihi batas maksimal 5 MB.');
                    return;
                }

                uploadBtn.disabled = true;
                uploadBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Mengunggah...';
                uploadFeedback.innerHTML = '';

                var formData = new FormData();
                formData.append('datasetFile', file);

                try {
                    var res = await fetch('../AiServlet?action=uploadAnalytics', {
                        method: 'POST',
                        headers: { 'X-CSRF-Token': csrfToken },
                        body: formData
                    });
                    var data = await res.json();
                    if (!res.ok || data.valid === false) {
                        showUploadFeedback('danger', data.error || 'Format dataset tidak sesuai Data Dictionary.');
                    } else if (data.uploaded) {
                        var sum = data.localSummary || {};
                        showUploadFeedback('success',
                            (data.message || 'Dataset berhasil diunggah.')
                            + (sum.rows ? ' (' + sum.rows + ' baris, rata-rata nilai ' + sum.avgScore + ')' : ''));
                        loadAnalytics();
                    } else {
                        var s = data.localSummary || {};
                        var previewText = (data.message || 'Validasi skema lokal lulus.')
                            + (s.rows ? ' Ringkasan lokal: ' + s.rows + ' siswa, perkiraan berisiko (< 70): '
                            + s.atRiskPreview + ', rata-rata nilai: ' + s.avgScore + '.' : '');
                        showUploadFeedback('warning', previewText);
                    }
                } catch (err) {
                    showUploadFeedback('danger', 'Gagal mengirim berkas ke server.');
                } finally {
                    uploadBtn.disabled = false;
                    uploadBtn.innerHTML = '<i class="bi bi-upload me-1"></i>Validasi &amp; Unggah Dataset';
                }
            });

            function showUploadFeedback(type, message) {
                uploadFeedback.innerHTML = '';
                var div = el('div', 'alert alert-' + type + ' small mb-0 text-break', message);
                div.style.wordBreak = 'break-word';
                uploadFeedback.appendChild(div);
            }

            document.getElementById('downloadSampleCsvBtn').addEventListener('click', function () {
                var csv = [
                    'student_id,nama_anonim,grade_level,attendance_rate,avg_time_per_question,topic_error_rate,completed_exams,avg_score,at_risk,dummy_data',
                    '1,Siswa 01,SD-4,0.88,48.5,0.32,4,78.5,0,True',
                    '2,Siswa 02,SMP-8,0.62,79.0,0.68,3,54.0,1,True'
                ].join('\n');
                var blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
                var url = URL.createObjectURL(blob);
                var a = document.createElement('a');
                a.href = url;
                a.download = 'contoh_dataset_ds.csv';
                document.body.appendChild(a);
                a.click();
                a.remove();
                URL.revokeObjectURL(url);
            });

            gradeFilter.addEventListener('change', loadAnalytics);
            topNFilter.addEventListener('change', loadAnalytics);
            reloadBtn.addEventListener('click', loadAnalytics);
            onlyAtRiskToggle.addEventListener('change', renderAtRiskTable);

            ExatuySentimentCard.init({
                baseUrl: '../AiServlet',
                csrfToken: csrfToken,
                containerId: 'aiPageSentimentBody',
                refreshBtnId: 'aiPageSentimentRefresh',
                testFormId: 'aiPageSentimentTestForm',
                testInputId: 'aiPageSentimentTestInput',
                testResultId: 'aiPageSentimentTestResult'
            });

            loadAnalytics();
        })();
    </script>
</body>
</html>
