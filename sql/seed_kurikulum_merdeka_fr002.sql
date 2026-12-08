-- ============================================================================
-- Seed Kurikulum Merdeka FR-002 (14 Materi + 56 Bank Soal SD 3-6 & SMP 7-9)
-- Idempotent: aman dijalankan berulang kali tanpa duplikasi baris.
-- ============================================================================

SET @curator := COALESCE(
    (SELECT id FROM users WHERE role = 'admin' AND tag = 'Pengajar' ORDER BY id LIMIT 1),
    (SELECT id FROM users WHERE role = 'admin' ORDER BY id LIMIT 1),
    1
);

-- 1. Pastikan kategori materi tersedia
INSERT INTO material_categories (nama, deskripsi, jenjang, mata_pelajaran, created_by, is_active)
SELECT 'Silabus Matematika SD', 'Materi Kurikulum Merdeka Matematika untuk siswa SD', 'SD', 'Matematika', @curator, TRUE
WHERE NOT EXISTS (SELECT 1 FROM material_categories WHERE nama = 'Silabus Matematika SD');
INSERT INTO material_categories (nama, deskripsi, jenjang, mata_pelajaran, created_by, is_active)
SELECT 'Silabus IPA SD', 'Materi Kurikulum Merdeka IPA untuk siswa SD', 'SD', 'IPA', @curator, TRUE
WHERE NOT EXISTS (SELECT 1 FROM material_categories WHERE nama = 'Silabus IPA SD');
INSERT INTO material_categories (nama, deskripsi, jenjang, mata_pelajaran, created_by, is_active)
SELECT 'Silabus Matematika SMP', 'Materi Kurikulum Merdeka Matematika untuk siswa SMP', 'SMP', 'Matematika', @curator, TRUE
WHERE NOT EXISTS (SELECT 1 FROM material_categories WHERE nama = 'Silabus Matematika SMP');
INSERT INTO material_categories (nama, deskripsi, jenjang, mata_pelajaran, created_by, is_active)
SELECT 'Silabus IPA SMP', 'Materi Kurikulum Merdeka IPA untuk siswa SMP', 'SMP', 'IPA', @curator, TRUE
WHERE NOT EXISTS (SELECT 1 FROM material_categories WHERE nama = 'Silabus IPA SMP');

-- 2. Pastikan kategori bank soal tersedia
INSERT INTO question_categories (name, description, created_by)
SELECT 'Matematika SD', 'Bank soal Kurikulum Merdeka Matematika SD kelas 3-6', @curator
WHERE NOT EXISTS (SELECT 1 FROM question_categories WHERE name = 'Matematika SD');
INSERT INTO question_categories (name, description, created_by)
SELECT 'IPA SD', 'Bank soal Kurikulum Merdeka IPA SD kelas 3-6', @curator
WHERE NOT EXISTS (SELECT 1 FROM question_categories WHERE name = 'IPA SD');
INSERT INTO question_categories (name, description, created_by)
SELECT 'Matematika SMP', 'Bank soal Kurikulum Merdeka Matematika SMP kelas 7-9', @curator
WHERE NOT EXISTS (SELECT 1 FROM question_categories WHERE name = 'Matematika SMP');
INSERT INTO question_categories (name, description, created_by)
SELECT 'IPA SMP', 'Bank soal Kurikulum Merdeka IPA SMP kelas 7-9', @curator
WHERE NOT EXISTS (SELECT 1 FROM question_categories WHERE name = 'IPA SMP');

-- 3. Seed 14 modul materi Kurikulum Merdeka (hapus versi KM sebelumnya agar bersih)
DELETE FROM materials WHERE title LIKE 'KM · %';

INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus Matematika SD' LIMIT 1),
       'KM · SD-3 Matematika — Bilangan Cacah, Nilai Tempat, dan Pengukuran', '## Nilai Tempat Bilangan Cacah

Bilangan cacah empat angka tersusun atas ribuan, ratusan, puluhan, dan satuan dari kiri ke kanan. Pada bilangan 3.475, angka 3 bernilai 3.000 (ribuan), angka 4 bernilai 400 (ratusan), angka 7 bernilai 70 (puluhan), dan angka 5 bernilai 5 (satuan). Memahami nilai tempat membantu penjumlahan dan pengurangan bersusun agar kolom sejajar.

## Konversi Satuan Waktu dan Panjang

Dalam satuan waktu baku: 1 jam = 60 menit dan 1 menit = 60 detik. Untuk mengubah jam ke menit, kalikan jumlah jam dengan 60 lalu tambahkan sisa menitnya, misalnya 2 jam 35 menit = (2 x 60) + 35 = 155 menit. Dalam satuan panjang baku: 1 km = 1.000 m dan 1 m = 100 cm, sehingga 3 km + 450 m = 3.000 + 450 = 3.450 meter.

## Keliling Persegi dan Persegi Panjang

Keliling bangun datar adalah jumlah seluruh panjang sisi tepinya. Keliling persegi dengan panjang sisi s adalah 4 x s. Keliling persegi panjang dengan panjang p dan lebar l adalah 2 x (p + l). Contoh: persegi panjang berukuran 12 cm x 8 cm memiliki keliling 2 x (12 + 8) = 40 cm.

Poin Kunci:
- 1 jam = 60 menit; 1 menit = 60 detik
- 1 km = 1.000 m; 1 m = 100 cm
- Keliling persegi = 4 x s; Keliling persegi panjang = 2 x (p + l)

Contoh Terapan:
Sebuah taman berbentuk persegi panjang berukuran panjang 12 cm dan lebar 8 cm pada denah. Keliling taman pada denah adalah 2 x (12 + 8) = 40 cm.', 'Memahami nilai tempat bilangan cacah hingga ribuan, konversi satuan waktu dan panjang baku, serta keliling bangun datar persegi dan persegi panjang.', 'text', 'SD-3', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus IPA SD' LIMIT 1),
       'KM · SD-3 IPA — Makhluk Hidup, Metamorfosis, dan Perubahan Wujud Zat', '## Ciri Makhluk Hidup dan Iritabilitas

Makhluk hidup memiliki ciri bernapas, memerlukan makanan, tumbuh, berkembang biak, bergerak, dan peka terhadap rangsang (iritabilitas). Contoh iritabilitas adalah daun tumbuhan putri malu yang segera mengatup ketika disentuh atau pupil mata manusia yang mengecil saat terkena cahaya terang.

## Metamorfosis Sempurna dan Tidak Sempurna

Metamorfosis adalah perubahan bentuk tubuh hewan selama siklus hidupnya. Metamorfosis sempurna memiliki empat tahap berbeda yaitu telur, larva, pupa (kepompong), dan imago (dewasa), contohnya pada kupu-kupu, nyamuk, dan katak. Metamorfosis tidak sempurna hanya melewati tiga tahap tanpa pupa: telur, nimfa, dan dewasa, contohnya belalang dan kecoa.

## Perubahan Wujud Benda

Pemanasan atau pendinginan dapat mengubah wujud zat tanpa membentuk zat baru. Membeku adalah perubahan cair menjadi padat (air menjadi es), mencair adalah padat menjadi cair, menguap adalah cair menjadi gas (air mendidih), mengembun adalah gas menjadi cair, menyublim adalah padat menjadi gas, dan mengkristal adalah gas menjadi padat.

Poin Kunci:
- Metamorfosis sempurna: Telur -> Larva -> Pupa -> Imago
- Membeku: cair -> padat; Menguap: cair -> gas
- Iritabilitas = kemampuan menanggapi rangsang

Contoh Terapan:
Air sirup yang dimasukkan ke dalam freezer membeku menjadi es loli merupakan contoh perubahan wujud dari cair menjadi padat.', 'Mengidentifikasi ciri makhluk hidup termasuk iritabilitas, tahapan metamorfosis sempurna, dan jenis perubahan wujud benda akibat kalor.', 'text', 'SD-3', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus Matematika SD' LIMIT 1),
       'KM · SD-4 Matematika — KPK, FPB, dan Luas Bangun Datar', '## Faktorisasi Prima, KPK, dan FPB

Kelipatan Persekutuan Terkecil (KPK) dicari dengan mengalikan semua faktor prima dan mengambil pangkat terbesar bila ada faktor sama. Contoh: 12 = 2^2 x 3 dan 18 = 2 x 3^2, sehingga KPK(12, 18) = 2^2 x 3^2 = 36. Faktor Persekutuan Terbesar (FPB) mengambil faktor prima yang sama saja dengan pangkat terkecil; FPB(24, 36) = 2^2 x 3 = 12.

## Soal Cerita Jadwal Bersamaan

Kata kunci ''menyala bersama lagi'', ''bertemu kembali'', atau ''jadwal bersamaan'' diselesaikan dengan KPK. Jika lampu A berkedip setiap 6 menit dan lampu B setiap 8 menit, KPK(6, 8) = 24 menit. Bila menyala bersamaan pukul 07.00, keduanya menyala bersama lagi pada pukul 07.24.

## Luas Bangun Datar Segitiga

Luas persegi panjang = p x l. Karena segitiga merupakan setengah bagian dari persegi panjang dengan alas dan tinggi yang sama, luas segitiga dirumuskan L = 1/2 x alas x tinggi. Segitiga dengan alas 14 cm dan tinggi 9 cm memiliki luas 1/2 x 14 x 9 = 63 cm2.

Poin Kunci:
- KPK = kali seluruh faktor prima, pangkat terbesar
- FPB = kali faktor prima sekutu, pangkat terkecil
- Luas segitiga = 1/2 x alas x tinggi

Contoh Terapan:
Dua lampu taman menyala bersama pukul 07.00. Jika lampu merah menyala setiap 6 menit dan lampu hijau setiap 8 menit, KPK(6, 8) = 24 sehingga keduanya menyala bersama lagi pukul 07.24.', 'Menentukan KPK dan FPB dengan faktorisasi prima untuk soal jadwal bersamaan atau pembagian sama rata, serta menghitung luas segitiga dan persegi panjang.', 'text', 'SD-4', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus IPA SD' LIMIT 1),
       'KM · SD-4 IPA — Gaya, Perubahan Energi, dan Sumber Daya Alam', '## Gaya Gesek dan Manfaatnya

Gaya adalah tarikan atau dorongan yang dapat mengubah gerak dan bentuk benda. Gaya gesek timbul ketika dua permukaan saling bersentuhan dengan arah berlawanan terhadap gerak benda. Alur bergerigi pada ban kendaraan dan pul pada telapak sepatu bola dirancang untuk memperbesar gaya gesek agar tidak mudah tergelincir.

## Transformasi Bentuk Energi

Energi tidak dapat diciptakan atau dimusnahkan, hanya berubah bentuk. Setrika listrik dan pemanggang roti mengubah energi listrik menjadi energi panas (kalor). Kipas angin mengubah listrik menjadi gerak, sedangkan panel surya (PLTS) menangkap energi cahaya matahari dan mengubahnya langsung menjadi energi listrik.

## Sumber Daya Alam Terbarukan dan Tak Terbarukan

Sumber daya alam yang dapat diperbarui meliputi air, angin, cahaya matahari, tumbuhan, dan hewan karena dapat pulih dalam waktu relatif singkat. Sumber daya alam yang tidak dapat diperbarui seperti batu bara, minyak bumi, dan gas alam terbentuk selama jutaan tahun sehingga pemakaiannya harus dihemat.

Poin Kunci:
- Setrika listrik: energi listrik -> energi panas
- Panel surya: energi cahaya matahari -> energi listrik
- SDA tak terbarukan: batu bara, minyak bumi, gas alam

Contoh Terapan:
Ban mobil dibuat beralur untuk memperbesar gaya gesek dengan aspal supaya mobil dapat direm dengan aman saat jalan basah.', 'Memahami peran gaya gesek dalam kehidupan, konversi antar bentuk energi pada peralatan harian, serta klasifikasi sumber daya alam terbarukan dan tak terbarukan.', 'text', 'SD-4', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus Matematika SD' LIMIT 1),
       'KM · SD-5 Matematika — Persen, Perbandingan, Kecepatan, dan Debit', '## Hubungan Pecahan, Desimal, dan Persen

Persen berarti per seratus (%). Untuk mengubah desimal ke persen, kalikan desimal dengan 100%, contoh 0,35 = 35/100 = 35%. Untuk mengubah rasio dalam soal cerita, tentukan nilai satu bagian terlebih dahulu. Jika kelereng Andi : Budi = 3 : 5 dan totalnya 40 butir, jumlah bagian = 3 + 5 = 8, maka kelereng Budi = (5/8) x 40 = 25 butir.

## Kecepatan, Jarak, dan Waktu

Kecepatan rata-rata (v) adalah jarak tempuh (s) dibagi waktu tempuh (t), ditulis v = s / t. Oleh karena itu s = v x t dan t = s / v. Jika mobil menempuh 180 km dalam 3 jam, kecepatan rata-ratanya 180 / 3 = 60 km/jam.

## Debit, Volume, dan Waktu

Debit (D) menunjukkan banyaknya volume fluida yang mengalir tiap satuan waktu: D = Volume / Waktu. Jika bak penampung bervolume 240 liter penuh dalam 12 menit, debit aliran keran adalah 240 / 12 = 20 liter/menit.

Poin Kunci:
- Persen = nilai pecahan x 100%
- v = s / t  (Kecepatan = Jarak / Waktu)
- D = V / t  (Debit = Volume / Waktu)

Contoh Terapan:
Keran air mengisi bak 240 liter sampai penuh selama 12 menit. Debit keran tersebut adalah 240 liter / 12 menit = 20 liter/menit.', 'Mengubah desimal dan pecahan menjadi persen, menghitung perbandingan bagian dari jumlah, serta menggunakan segitiga rumus kecepatan dan debit air.', 'text', 'SD-5', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus IPA SD' LIMIT 1),
       'KM · SD-5 IPA — Sistem Pernapasan, Pencernaan, dan Rantai Makanan', '## Sistem Pernapasan Manusia

Udara masuk melalui rongga hidung (disaring rambut hidung dan dihangatkan), lalu melewati faring, laring, trakea, bronkus, bronkiolus, dan berakhir di kantong kecil bernama alveolus. Di dalam dinding tipis alveolus inilah terjadi pertukaran oksigen (O2) masuk ke darah dan karbon dioksida (CO2) dilepas keluar tubuh.

## Sistem Pencernaan dan Enzim

Pencernaan berlangsung secara mekanis dan kimiawi. Di rongga mulut, kelenjar ludah menghasilkan enzim ptialin (amilase) yang memecah zat tepung (amilum) menjadi gula maltosa. Di lambung ada asam klorida (HCl) dan pepsin untuk protein, sedangkan penyerapan sari makanan terbanyak berlangsung di usus halus.

## Rantai Makanan dalam Ekosistem

Rantai makanan adalah urutan perpindahan energi makanan dari produsen (tumbuhan hijau atau fitoplankton) menuju konsumen tingkat I (herbivora), konsumen tingkat II, konsumen puncak, lalu diuraikan oleh dekomposer (bakteri/jamur). Contoh di sawah: Padi -> belalang -> katak -> ular -> pengurai.

Poin Kunci:
- Alveolus = tempat pertukaran O2 dan CO2 di paru-paru
- Enzim ptialin = mengubah amilum -> gula sederhana di mulut
- Produsen ekosistem perairan = fitoplankton / tumbuhan air

Contoh Terapan:
Saat mengunyah nasi putih agak lama, rasanya menjadi sedikit manis karena enzim ptialin di air liur mengubah zat tepung nasi menjadi gula.', 'Memahami fungsi alveolus dan enzim pencernaan pada manusia serta hubungan produsen, konsumen, dan pengurai dalam rantai makanan.', 'text', 'SD-5', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus Matematika SD' LIMIT 1),
       'KM · SD-6 Matematika — Lingkaran, Bangun Ruang, dan Statistika Dasar', '## Keliling dan Luas Lingkaran

Konstanta pi mendekati 22/7 (dipakai jika jari-jari atau diameter kelipatan 7) atau 3,14. Keliling lingkaran dirumuskan K = pi x d atau K = 2 x pi x r. Luas lingkaran dirumuskan L = pi x r^2. Contoh: untuk r = 14 cm, L = (22/7) x 14 x 14 = 616 cm2. Untuk d = 20 cm, K = 3,14 x 20 = 62,8 cm.

## Volume Kubus dan Balok

Volume menunjukkan isi bangun ruang dalam satuan kubik (cm3 atau m3). Volume kubus = s^3, sedangkan volume balok = panjang x lebar x tinggi (p x l x t). Akuarium berbentuk balok ukuran 10 cm x 6 cm x 5 cm bervolume 10 x 6 x 5 = 300 cm3.

## Pengolahan Data: Mean, Median, Modus

Mean (rata-rata hitung) diperoleh dari jumlah seluruh nilai data dibagi banyaknya data. Median adalah nilai tengah setelah data diurutkan, dan modus adalah nilai yang paling sering muncul. Rata-rata dari data 70, 80, 90, 80, 100 adalah (70 + 80 + 90 + 80 + 100) / 5 = 420 / 5 = 84.

Poin Kunci:
- Keliling lingkaran = pi x d = 2 x pi x r
- Luas lingkaran = pi x r^2; Volume balok = p x l x t
- Mean = Jumlah semua data / Banyaknya data

Contoh Terapan:
Sebuah lingkaran memiliki jari-jari 14 cm. Karena 14 habis dibagi 7, gunakan pi = 22/7 sehingga Luas = (22/7) x 14 x 14 = 616 cm2.', 'Menghitung keliling dan luas lingkaran menggunakan phi 22/7 atau 3,14, menentukan volume balok/kubus, serta menghitung rata-rata (mean) sekumpulan data.', 'text', 'SD-6', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus IPA SD' LIMIT 1),
       'KM · SD-6 IPA — Tata Surya, Adaptasi Makhluk Hidup, dan Rangkaian Listrik Dasar', '## Tata Surya dan Gerhana Bulan

Delapan planet yang mengorbit Matahari berturut-turut dari terdekat adalah Merkurius, Venus, Bumi, Mars (planet dalam berbatu), lalu Jupiter, Saturnus, Uranus, Neptunus (planet luar raksasa gas). Jupiter merupakan planet terbesar di tata surya. Gerhana bulan total terjadi ketika posisi Matahari, Bumi, dan Bulan segaris sehingga Bulan masuk ke bayangan umbra Bumi.

## Adaptasi Morfologi Tumbuhan

Makhluk hidup menyesuaikan diri agar bertahan hidup di habitatnya. Kaktus di gurun gersang memodifikasi daunnya menjadi duri tajam untuk memperkecil penguapan air (transpirasi) sekaligus melindungi diri dari pemangsa, sementara batangnya tebal berdaging untuk menyimpan cadangan air.

## Rangkaian Listrik Seri dan Paralel

Pada rangkaian seri, komponen disusun satu jalur tanpa cabang sehingga jika satu lampu putus semua lampu ikut padam. Pada rangkaian paralel, komponen dipasang bercabang sehingga tegangan tiap cabang sama dan jika satu lampu mati atau dilepas, lampu di cabang lain tetap menyala.

Poin Kunci:
- Gerhana Bulan: Matahari - Bumi - Bulan segaris
- Planet terbesar tata surya: Jupiter
- Rangkaian paralel: satu lampu padam, lampu lain tetap menyala

Contoh Terapan:
Instalasi lampu kamar di rumah dipasang secara paralel agar kita dapat mematikan lampu kamar tidur tanpa memadamkan lampu ruang tamu.', 'Memahami susunan planet tata surya dan posisi gerhana bulan, adaptasi morfologi tumbuhan gurun, serta keunggulan rangkaian listrik paralel.', 'text', 'SD-6', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus Matematika SMP' LIMIT 1),
       'KM · SMP-7 Matematika — Bilangan Bulat, Perbandingan Senilai/Berbalik Nilai, Aritmetika Sosial, dan Himpunan', '## Operasi Campuran Bilangan Bulat

Urutan operasi hitung: tanda kurung, perpangkatan, perkalian atau pembagian dari kiri ke kanan, lalu penjumlahan atau pengurangan. Ingat tanda perkalian: positif x negatif = negatif, negatif x negatif = positif, dan mengurangkan bilangan negatif berarti menambah. Contoh: (-15) + 8 x (-3) - (-9) = -15 - 24 + 9 = -30.

## Perbandingan Berbalik Nilai dan Aritmetika Sosial

Pada perbandingan berbalik nilai (misal jumlah pekerja vs lama hari kerja), hasil kali kedua besaran tetap: P1 x H1 = P2 x H2. Jika 12 pekerja menyelesaikan tugas dalam 20 hari, maka untuk selesai 15 hari diperlukan (12 x 20) / 15 = 16 orang. Untuk aritmetika sosial, harga setelah diskon d% = Harga Awal x (100% - d%).

## Himpunan dan Diagram Venn

Untuk dua himpunan A dan B dalam semesta S berlaku: n(S) = n(A) + n(B) - n(A irisan B) + n(tidak suka keduanya). Pengurangan irisan menghindari penghitungan ganda bagi anggota yang masuk keduanya.

Poin Kunci:
- Perbandingan berbalik nilai: P1 x t1 = P2 x t2
- Harga bayar = Harga awal - (Diskon% x Harga awal)
- n(S) = n(A) + n(B) - n(A n B) + n((A u B)'')

Contoh Terapan:
Dari 35 siswa, 20 suka Matematika, 18 suka IPA, dan 8 suka keduanya. Banyak siswa yang tidak suka keduanya = 35 - (20 + 18 - 8) = 5 siswa.', 'Mengoperasikan bilangan bulat campuran sesuai urutan prioritas, membedakan perbandingan berbalik nilai, menghitung harga setelah diskon, dan menyelesaikan soal irisan himpunan.', 'text', 'SMP-7', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus IPA SMP' LIMIT 1),
       'KM · SMP-7 IPA — Besaran Pokok SI, Konversi Suhu, Kalor, dan Klasifikasi Materi', '## Besaran Pokok dan Satuan Internasional

Tujuh besaran pokok dalam SI meliputi panjang (meter), massa (kilogram), waktu (sekon), suhu (kelvin), kuat arus listrik (ampere), intensitas cahaya (kandela), dan jumlah zat (mol). Luas, volume, massa jenis, dan kecepatan merupakan besaran turunan yang diturunkan dari besaran pokok.

## Skala Suhu dan Asas Kalor

Perbandingan skala termometer C : R : (F - 32) : (K - 273) = 5 : 4 : 9 : 5. Contoh: 45 derajat Celcius = (4/5) x 45 = 36 derajat Reamur. Kalor yang diperlukan untuk menaikkan suhu zat bermassa m adalah Q = m x c x delta_T, dengan c kalor jenis (untuk air c = 4.200 J/kg.C).

## Unsur, Senyawa, dan Campuran

Campuran homogen memiliki komposisi seragam di seluruh bagian dan tidak menyisakan endapan bila didiamkan, disebut larutan (contoh: air garam atau larutan gula). Campuran heterogen masih menampakkan batas komponennya, seperti campuran air dan pasir.

Poin Kunci:
- T_R = (4/5) x T_C;  T_K = T_C + 273
- Q = m x c x delta_T  (Kalor sensibel)
- Larutan gula = campuran homogen (satu fase)

Contoh Terapan:
Menghitung kalor memanaskan 2 kg air (c = 4.200 J/kg.C) dari 20 C ke 70 C: Q = 2 x 4.200 x (70 - 20) = 420.000 Joule.', 'Mengenal tujuh besaran pokok SI, mengonversi skala suhu Celcius-Reamur-Fahrenheit-Kelvin, menghitung energi kalor Q = m.c.deltaT, serta membedakan larutan homogen dan heterogen.', 'text', 'SMP-7', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus Matematika SMP' LIMIT 1),
       'KM · SMP-8 Matematika — Teorema Pythagoras, Relasi Fungsi, Gradien, dan SPLDV', '## Teorema Pythagoras

Pada segitiga siku-siku dengan sisi siku-siku a dan b serta sisi miring (hipotenusa) c berlaku c^2 = a^2 + b^2. Triple Pythagoras yang sering muncul antara lain (3, 4, 5), (5, 12, 13), (8, 15, 17), serta kelipatannya seperti (9, 12, 15).

## Relasi, Fungsi, dan Gradien Garis Lurus

Nilai fungsi f(x) = ax + b pada input x = k diperoleh dengan mensubstitusikan k menggantikan x. Gradien (kemiringan) garis lurus m yang melewati dua titik (x1, y1) dan (x2, y2) adalah m = (y2 - y1) / (x2 - x1). Untuk titik (2, 3) dan (6, 11), gradien m = (11 - 3) / (6 - 2) = 8 / 4 = 2.

## Sistem Persamaan Linear Dua Variabel (SPLDV)

SPLDV dua persamaan diselesaikan melalui metode eliminasi (menyamakan koefisien salah satu variabel lalu mengurangkan/menjumlahkan) maupun substitusi untuk memperoleh nilai kedua variabel secara eksak.

Poin Kunci:
- Pythagoras: c = sqrt(a^2 + b^2)
- Gradien: m = (y2 - y1) / (x2 - x1)
- SPLDV: metode eliminasi dan substitusi

Contoh Terapan:
Harga 2 buku dan 3 pensil adalah Rp17.000, sedangkan 1 buku dan 1 pensil Rp7.000. Kalikan persamaan kedua dengan 2 -> 2 buku + 2 pensil = Rp14.000, selisihnya memberi 1 pensil = Rp3.000 dan 1 buku = Rp4.000.', 'Menghitung sisi segitiga siku-siku dengan Pythagoras, mengevaluasi nilai fungsi linear, menentukan gradien garis dari dua titik, dan menyelesaikan Sistem Persamaan Linear Dua Variabel.', 'text', 'SMP-8', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus IPA SMP' LIMIT 1),
       'KM · SMP-8 IPA — Pesawat Sederhana, Tekanan Hidrostatis, Gelombang, dan Optik', '## Pesawat Sederhana: Bidang Miring dan Tuas

Pesawat sederhana mempermudah usaha manusia. Pada bidang miring dengan panjang lintasan s dan tinggi h, keuntungan mekanis (KM) adalah KM = s / h = beban / kuasa. Bidang miring sepanjang 4 m untuk menaikkan peti setinggi 1 m memberi KM = 4 / 1 = 4 kali.

## Tekanan Hidrostatis Zat Cair

Zat cair diam menekan ke segala arah sebanding massa jenis zat cair (rho), percepatan gravitasi (g), dan kedalaman dari permukaan (h): Ph = rho x g x h. Semakin dalam penyelam turun, tekanan hidrostatis semakin besar.

## Getaran, Gelombang, dan Cahaya

Cepat rambat gelombang v menghubungkan frekuensi f (Hz) dan panjang gelombang lambda (m) lewat persamaan v = f x lambda. Di bidang optik, cermin cembung bersifat divergen dan selalu membentuk bayangan maya, tegak, diperkecil dengan area pandang luas, ideal sebagai spion kendaraan.

Poin Kunci:
- KM Bidang Miring = s / h
- Tekanan Hidrostatis: Ph = rho x g x h
- Cepat rambat gelombang: v = f x lambda

Contoh Terapan:
Gelombang tali berfrekuensi 50 Hz dengan panjang gelombang 0,6 m merambat dengan kelajuan v = 50 x 0,6 = 30 m/s.', 'Menghitung keuntungan mekanis bidang miring dan tuas, menentukan tekanan hidrostatis zat cair, menghitung cepat rambat gelombang, dan memahami sifat bayangan cermin cembung.', 'text', 'SMP-8', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus Matematika SMP' LIMIT 1),
       'KM · SMP-9 Matematika — Perpangkatan, Persamaan Kuadrat, Kesebangunan, dan Bangun Ruang Sisi Lengkung', '## Sifat Bilangan Berpangkat (Eksponen)

Untuk basis sama tak nol berlaku aturan perkalian pangkat a^m x a^n = a^(m+n), aturan pembagian a^m / a^n = a^(m-n), dan aturan pangkat dipangkatkan (a^m)^n = a^(m x n). Misalnya (2^5 x 2^3) / 2^4 = 2^(5+3-4) = 2^4 = 16.

## Persamaan Kuadrat dan Kesebangunan

Persamaan kuadrat ax^2 + bx + c = 0 dapat difaktorkan menjadi (x - p)(x - q) = 0 ketika p + q = -b/a dan p.q = c/a. Pada dua bangun datar sebangun, sudut bersesuaian sama besar dan rasio panjang sisi bersesuaian bernilai konstan.

## Bangun Ruang Sisi Lengkung (Tabung, Kerucut, Bola)

Volume tabung berjari-jari alas r dan tinggi t adalah luas alas dikali tinggi: V = pi x r^2 x t. Volume kerucut adalah 1/3 dari volume tabung yang alas dan tingginya sama (1/3 x pi x r^2 x t), sedangkan volume bola adalah 4/3 x pi x r^3.

Poin Kunci:
- a^m x a^n / a^k = a^(m + n - k)
- x^2 - (p+q)x + pq = (x - p)(x - q) = 0
- Volume tabung = pi x r^2 x t

Contoh Terapan:
Tabung berjari-jari 7 cm dan tinggi 10 cm memiliki volume (22/7) x 7 x 7 x 10 = 154 x 10 = 1.540 cm3.', 'Menyederhanakan bilangan berpangkat, mencari akar persamaan kuadrat dengan pemfaktoran, memecahkan perbandingan sisi sebangun, serta menghitung volume tabung.', 'text', 'SMP-9', @curator, FALSE, TRUE;
INSERT INTO materials (category_id, title, content, summary, file_type, target_tags, generated_by, is_generated, is_active)
SELECT (SELECT id FROM material_categories WHERE nama = 'Silabus IPA SMP' LIMIT 1),
       'KM · SMP-9 IPA — Pewarisan Sifat, Listrik Dinamis Hukum Ohm, dan Elektromagnetik', '## Pewarisan Sifat Hukum Mendel

Pada persilangan monohibrid dominan penuh antara dua individu heterozigot (Mm x Mm), gamet yang terbentuk adalah M dan m. Kombinasi genotipe F2 berupa 1 MM : 2 Mm : 1 mm, sehingga rasio fenotipe keturunan F2 adalah 3 sifat dominan : 1 sifat resesif.

## Listrik Dinamis: Hukum Ohm dan Energi Listrik

Hukum Ohm menyatakan besar tegangan (V, volt) sebanding dengan kuat arus listrik (I, ampere) dan hambatan (R, ohm): V = I x R. Daya listrik adalah P = V x I (watt), dan energi listrik yang dipakai selama t jam adalah W = P x t (dibagi 1.000 untuk satuan kWh pada tagihan PLN).

## Kemagnetan dan Transformator

Transformator (trafo) mengubah besar tegangan arus bolak-balik (AC) sesuai perbandingan lilitan Vp / Vs = Np / Ns. Trafo step-up menaikkan tegangan (Ns > Np), sedangkan trafo step-down menurunkan tegangan (Ns < Np).

Poin Kunci:
- Persilangan Mm x Mm -> rasio fenotipe F2 = 3 : 1
- Hukum Ohm: V = I x R; Energi: W(kWh) = (Watt x Jam) / 1.000
- Trafo step-down: jumlah lilitan sekunder Ns < primer Np

Contoh Terapan:
Setrika 300 Watt menyala selama 2 jam memakai energi listrik sebesar 300 x 2 = 600 Wh = 0,6 kWh.', 'Menentukan rasio persilangan monohibrid Mendel, menggunakan Hukum Ohm V = I.R, menghitung energi listrik dalam kWh, dan memahami prinsip transformator step-down.', 'text', 'SMP-9', @curator, FALSE, TRUE;

-- 4. Seed 56 soal terkurasi ke bank soal (idempotent per question_text + is_bank_question)
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Pada bilangan 3.475, angka 4 menempati nilai tempat ...', 'Ribuan', 'Ratusan', 'Puluhan', 'Satuan',
       'B', 1, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Dari kanan ke kiri nilai tempat adalah satuan (5), puluhan (7), ratusan (4), dan ribuan (3), sehingga angka 4 bernilai 400 atau menempati ratusan.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Pada bilangan 3.475, angka 4 menempati nilai tempat ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Hasil konversi dari 2 jam 35 menit ke dalam satuan menit adalah ...', '155 menit', '145 menit', '125 menit', '95 menit',
       'A', 2, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Karena 1 jam sama dengan 60 menit, maka 2 jam = 2 x 60 = 120 menit. Ditambah 35 menit menjadi 120 + 35 = 155 menit.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Hasil konversi dari 2 jam 35 menit ke dalam satuan menit adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Panjang lintasan lari 3 km lebih 450 m jika dinyatakan dalam meter adalah ...', '750 m', '3.045 m', '3.450 m', '34.500 m',
       'C', 3, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, '1 km = 1.000 m, sehingga 3 km = 3.000 m. Jika ditambah 450 m hasilnya 3.000 + 450 = 3.450 m.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Panjang lintasan lari 3 km lebih 450 m jika dinyatakan dalam meter adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Sebuah buku tulis berbentuk persegi panjang berukuran panjang 12 cm dan lebar 8 cm. Keliling buku tulis tersebut adalah ...', '20 cm', '32 cm', '96 cm', '40 cm',
       'D', 4, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Keliling persegi panjang = 2 x (panjang + lebar) = 2 x (12 + 8) = 2 x 20 = 40 cm.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Sebuah buku tulis berbentuk persegi panjang berukuran panjang 12 cm dan lebar 8 cm. Keliling buku tulis tersebut adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Urutan tahap metamorfosis sempurna pada kupu-kupu yang benar adalah ...', 'Telur -> larva (ulat) -> pupa (kepompong) -> imago (kupu-kupu)', 'Telur -> nimfa -> kepompong -> kupu-kupu dewasa', 'Telur -> pupa -> larva -> kupu-kupu dewasa', 'Larva -> telur -> kepompong -> kupu-kupu dewasa',
       'A', 5, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Metamorfosis sempurna memiliki 4 fase berurutan: telur menetas menjadi larva (ulat), berubah menjadi pupa (kepompong), lalu menjadi kupu-kupu dewasa (imago).'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Urutan tahap metamorfosis sempurna pada kupu-kupu yang benar adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Air yang ditaruh di dalam freezer berubah menjadi es batu. Peristiwa perubahan wujud tersebut dinamakan ...', 'Mencair', 'Membeku', 'Menguap', 'Menyublim',
       'B', 6, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Membeku adalah perubahan wujud zat dari cair (air) menjadi padat (es) akibat pelepasan kalor atau pendinginan.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Air yang ditaruh di dalam freezer berubah menjadi es batu. Peristiwa perubahan wujud tersebut dinamakan ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Daun tumbuhan putri malu segera mengatup ketika disentuh tangan. Hal itu menunjukkan ciri makhluk hidup berupa ...', 'Bernapas', 'Memerlukan nutrisi', 'Peka terhadap rangsang (iritabilitas)', 'Berkembang biak',
       'C', 7, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Kemampuan makhluk hidup merespons sentuhan, cahaya, atau perubahan lingkungan disebut peka terhadap rangsang (iritabilitas).'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Daun tumbuhan putri malu segera mengatup ketika disentuh tangan. Hal itu menunjukkan ciri makhluk hidup berupa ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Pakaian basah yang dijemur di bawah terik matahari menjadi kering karena terjadi peristiwa ...', 'Membeku (cair menjadi padat)', 'Mengembun (gas menjadi cair)', 'Mengkristal (gas menjadi padat)', 'Menguap (cair menjadi gas)',
       'D', 8, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Air di pakaian menerima panas matahari lalu menguap berubah wujud dari cair menjadi uap air (gas).'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Pakaian basah yang dijemur di bawah terik matahari menjadi kering karena terjadi peristiwa ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Kelipatan Persekutuan Terkecil (KPK) dari bilangan 12 dan 18 adalah ...', '6', '36', '54', '72',
       'B', 9, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Faktorisasi prima 12 = 2^2 x 3 dan 18 = 2 x 3^2. Ambil semua faktor dengan pangkat tertinggi: 2^2 x 3^2 = 4 x 9 = 36.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Kelipatan Persekutuan Terkecil (KPK) dari bilangan 12 dan 18 adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Faktor Persekutuan Terbesar (FPB) dari 24 dan 36 adalah ...', '6', '8', '12', '72',
       'C', 10, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, '24 = 2^3 x 3 dan 36 = 2^2 x 3^2. Faktor yang sama dengan pangkat terkecil adalah 2^2 x 3 = 4 x 3 = 12.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Faktor Persekutuan Terbesar (FPB) dari 24 dan 36 adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Sebuah segitiga memiliki panjang alas 14 cm dan tinggi 9 cm. Luas segitiga tersebut adalah ...', '63 cm2', '126 cm2', '23 cm2', '46 cm2',
       'A', 11, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Luas segitiga = 1/2 x alas x tinggi = 1/2 x 14 x 9 = 7 x 9 = 63 cm2.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Sebuah segitiga memiliki panjang alas 14 cm dan tinggi 9 cm. Luas segitiga tersebut adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Lampu A menyala setiap 6 menit dan lampu B setiap 8 menit. Jika keduanya menyala bersama pukul 07.00, kapan keduanya menyala bersama lagi?', '07.14', '07.18', '07.48', '07.24',
       'D', 12, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Cari KPK(6, 8) = 24 menit. Maka 07.00 + 24 menit = pukul 07.24.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Lampu A menyala setiap 6 menit dan lampu B setiap 8 menit. Jika keduanya menyala bersama pukul 07.00, kapan keduanya menyala bersama lagi?');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Pada setrika listrik yang sedang dipakai, energi listrik diubah menjadi energi ...', 'Panas (kalor)', 'Gerak', 'Bunyi', 'Kimia',
       'A', 13, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Elemen pemanas di dalam setrika mengubah arus listrik menjadi energi panas untuk merapikan pakaian.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Pada setrika listrik yang sedang dipakai, energi listrik diubah menjadi energi ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Batu bara, minyak bumi, dan gas alam termasuk sumber daya alam yang ...', 'Selalu pulih dalam hitungan hari', 'Tidak dapat diperbarui', 'Dapat diciptakan ulang secara instan', 'Berasal dari air hujan saja',
       'B', 14, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Bahan bakar fosil terbentuk selama jutaan tahun di dalam kerak bumi sehingga tergolong sumber daya alam tidak dapat diperbarui.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Batu bara, minyak bumi, dan gas alam termasuk sumber daya alam yang ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Contoh pemanfaatan gaya gesek yang sengaja diperbesar agar lebih aman adalah ...', 'Pemberian oli pada rantai sepeda', 'Pemasangan roda pada kaki lemari berat', 'Permukaan ban kendaraan dan sol sepatu yang dibuat beralur', 'Menaburkan bedak pada papan karambol',
       'C', 15, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Alur pada ban dan sol sepatu memperbesar gaya gesek dengan permukaan jalan agar tidak mudah tergelincir.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Contoh pemanfaatan gaya gesek yang sengaja diperbesar agar lebih aman adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Pembangkit Listrik Tenaga Surya (PLTS) memanfaatkan sumber energi terbarukan berupa ...', 'Angin kencang', 'Aliran sungai', 'Panas bumi', 'Cahaya matahari',
       'D', 16, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Panel sel surya pada PLTS menyerap energi cahaya matahari dan mengonversinya menjadi arus listrik.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Pembangkit Listrik Tenaga Surya (PLTS) memanfaatkan sumber energi terbarukan berupa ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Bilangan desimal 0,35 jika ditulis dalam bentuk persen adalah ...', '35%', '3,5%', '0,35%', '350%',
       'A', 17, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, '0,35 = 35/100 = 35%. Cara cepat: kalikan bilangan desimal dengan 100 lalu beri tanda %.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Bilangan desimal 0,35 jika ditulis dalam bentuk persen adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Sebuah mobil menempuh jarak 180 km dalam waktu 3 jam. Kecepatan rata-rata mobil tersebut adalah ...', '45 km/jam', '60 km/jam', '90 km/jam', '540 km/jam',
       'B', 18, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Kecepatan = jarak / waktu = 180 km / 3 jam = 60 km/jam.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Sebuah mobil menempuh jarak 180 km dalam waktu 3 jam. Kecepatan rata-rata mobil tersebut adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Sebuah keran mengalirkan air hingga memenuhi bak bervolume 240 liter selama 12 menit. Debit air keran adalah ...', '12 liter/menit', '15 liter/menit', '20 liter/menit', '30 liter/menit',
       'C', 19, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Debit = volume / waktu = 240 liter / 12 menit = 20 liter/menit.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Sebuah keran mengalirkan air hingga memenuhi bak bervolume 240 liter selama 12 menit. Debit air keran adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Perbandingan kelereng Andi dan Budi adalah 3 : 5. Jika jumlah seluruh kelereng mereka 40 butir, banyak kelereng Budi adalah ...', '15 butir', '20 butir', '24 butir', '25 butir',
       'D', 20, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Jumlah rasio = 3 + 5 = 8. Kelereng Budi = (5/8) x 40 = 5 x 5 = 25 butir.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Perbandingan kelereng Andi dan Budi adalah 3 : 5. Jika jumlah seluruh kelereng mereka 40 butir, banyak kelereng Budi adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Bagian paru-paru tempat berlangsungnya pertukaran oksigen dan karbon dioksida dengan pembuluh darah adalah ...', 'Trakea', 'Alveolus', 'Bronkus', 'Laring',
       'B', 21, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Alveolus berbentuk gelembung berdinding tipis yang dikelilingi kapiler darah sebagai lokasi pertukaran gas O2 dan CO2.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Bagian paru-paru tempat berlangsungnya pertukaran oksigen dan karbon dioksida dengan pembuluh darah adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Enzim ptialin yang terdapat dalam air ludah di rongga mulut berfungsi untuk ...', 'Mengubah zat tepung (amilum) menjadi gula sederhana', 'Menggumpalkan protein susu di lambung', 'Mengemulsikan lemak di usus halus', 'Membunuh kuman dengan asam kuat',
       'A', 22, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Air ludah mengandung enzim ptialin (amilase) yang mencerna amilum (karbohidrat kompleks) menjadi maltosa.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Enzim ptialin yang terdapat dalam air ludah di rongga mulut berfungsi untuk ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Urutan rantai makanan pada ekosistem sawah yang paling tepat adalah ...', 'Belalang -> padi -> katak -> ular', 'Katak -> ular -> belalang -> padi', 'Padi -> belalang -> katak -> ular -> pengurai', 'Ular -> katak -> pengurai -> padi',
       'C', 23, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Rantai makanan selalu dimulai dari produsen (padi), lalu konsumen I (belalang), konsumen II (katak), konsumen III (ular), hingga pengurai.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Urutan rantai makanan pada ekosistem sawah yang paling tepat adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Organisme yang berperan sebagai produsen utama dalam ekosistem danau atau laut adalah ...', 'Ikan karnivora besar', 'Zooplankton pemakan hewan kecil', 'Jamur pengurai', 'Fitoplankton dan tumbuhan air',
       'D', 24, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Fitoplankton dan tumbuhan air memiliki klorofil untuk menyusun makanannya sendiri sehingga berperan sebagai produsen.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Organisme yang berperan sebagai produsen utama dalam ekosistem danau atau laut adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Luas lingkaran yang memiliki panjang jari-jari 14 cm (gunakan pi = 22/7) adalah ...', '616 cm2', '308 cm2', '88 cm2', '154 cm2',
       'A', 25, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Luas = pi x r x r = (22/7) x 14 x 14 = 22 x 2 x 14 = 44 x 14 = 616 cm2.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Luas lingkaran yang memiliki panjang jari-jari 14 cm (gunakan pi = 22/7) adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Sebuah tutup toples berbentuk lingkaran berdiameter 20 cm (pi = 3,14). Keliling tutup toples adalah ...', '31,4 cm', '62,8 cm', '314 cm', '125,6 cm',
       'B', 26, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Keliling lingkaran = pi x diameter = 3,14 x 20 = 62,8 cm.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Sebuah tutup toples berbentuk lingkaran berdiameter 20 cm (pi = 3,14). Keliling tutup toples adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Sebuah kotak balok memiliki panjang 10 cm, lebar 6 cm, dan tinggi 5 cm. Volume kotak tersebut adalah ...', '110 cm3', '220 cm3', '300 cm3', '600 cm3',
       'C', 27, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Volume balok = panjang x lebar x tinggi = 10 x 6 x 5 = 300 cm3.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Sebuah kotak balok memiliki panjang 10 cm, lebar 6 cm, dan tinggi 5 cm. Volume kotak tersebut adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Nilai ulangan Matematika Rani adalah 70, 80, 90, 80, dan 100. Nilai rata-rata (mean) ulangan Rani adalah ...', '80', '82', '85', '84',
       'D', 28, (SELECT id FROM question_categories WHERE name = 'Matematika SD' LIMIT 1), TRUE, 'Jumlah nilai = 70 + 80 + 90 + 80 + 100 = 420. Rata-rata = 420 / 5 = 84.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Nilai ulangan Matematika Rani adalah 70, 80, 90, 80, dan 100. Nilai rata-rata (mean) ulangan Rani adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Gerhana bulan terjadi apabila posisi benda langit dalam satu garis lurus adalah ...', 'Matahari - Bulan - Bumi', 'Matahari - Bumi - Bulan', 'Bumi - Matahari - Bulan', 'Bulan - Mars - Bumi',
       'B', 29, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Pada gerhana bulan, Bumi berada tepat di antara Matahari dan Bulan sehingga cahaya Matahari menuju Bulan terhalang Bumi.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Gerhana bulan terjadi apabila posisi benda langit dalam satu garis lurus adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Planet terbesar di sistem tata surya kita yang termasuk kelompok planet luar adalah ...', 'Jupiter', 'Mars', 'Venus', 'Neptunus',
       'A', 30, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Jupiter adalah planet kelima dari Matahari sekaligus planet terbesar di tata surya yang tersusun terutama atas gas.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Planet terbesar di sistem tata surya kita yang termasuk kelompok planet luar adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Tumbuhan kaktus memiliki daun berbentuk duri tajam terutama untuk ...', 'Menyerap oksigen dari gurun', 'Mempercepat pertumbuhan buah', 'Mengurangi penguapan air (transpirasi)', 'Memudahkan mengapung di air',
       'C', 31, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Di lingkungan gurun yang panas dan kering, luas daun diperkecil menjadi duri agar air di dalam batang tidak banyak menguap.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Tumbuhan kaktus memiliki daun berbentuk duri tajam terutama untuk ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Alasan pemasangan lampu rumah menggunakan rangkaian paralel dibandingkan rangkaian seri adalah ...', 'Kabel yang digunakan selalu paling sedikit', 'Membuat baterai cepat habis', 'Nyala lampu jauh lebih redup', 'Jika satu lampu dimatikan, lampu di ruangan lain tetap menyala',
       'D', 32, (SELECT id FROM question_categories WHERE name = 'IPA SD' LIMIT 1), TRUE, 'Rangkaian paralel memiliki jalur bercabang terpisah sehingga memutus satu saklar tidak memadamkan cabang lainnya.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Alasan pemasangan lampu rumah menggunakan rangkaian paralel dibandingkan rangkaian seri adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Hasil dari (-15) + 8 x (-3) - (-9) adalah ...', '-30', '-48', '0', '-12',
       'A', 33, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'Kerjakan perkalian lebih dulu: 8 x (-3) = -24. Lalu hitung -15 + (-24) - (-9) = -39 + 9 = -30.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Hasil dari (-15) + 8 x (-3) - (-9) adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Suatu pekerjaan dapat diselesaikan 12 orang dalam 20 hari. Jika harus selesai dalam 15 hari, jumlah pekerja yang diperlukan adalah ...', '9 orang', '16 orang', '18 orang', '15 orang',
       'B', 34, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'Perbandingan berbalik nilai: P2 x 15 = 12 x 20 -> P2 = 240 / 15 = 16 orang pekerja.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Suatu pekerjaan dapat diselesaikan 12 orang dalam 20 hari. Jika harus selesai dalam 15 hari, jumlah pekerja yang diperlukan adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Harga normal sebuah tas sekolah adalah Rp200.000 dengan diskon toko 15%. Harga yang harus dibayar pembeli adalah ...', 'Rp150.000', 'Rp185.000', 'Rp170.000', 'Rp160.000',
       'C', 35, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'Besar diskon = 15% x Rp200.000 = Rp30.000. Harga bayar = Rp200.000 - Rp30.000 = Rp170.000.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Harga normal sebuah tas sekolah adalah Rp200.000 dengan diskon toko 15%. Harga yang harus dibayar pembeli adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Dari 35 siswa kelas 7, sebanyak 20 siswa suka Matematika, 18 siswa suka IPA, dan 8 siswa suka keduanya. Banyak siswa yang tidak suka keduanya adalah ...', '2 siswa', '3 siswa', '11 siswa', '5 siswa',
       'D', 36, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'Yang suka minimal salah satu = 20 + 18 - 8 = 30 siswa. Yang tidak suka keduanya = 35 - 30 = 5 siswa.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Dari 35 siswa kelas 7, sebanyak 20 siswa suka Matematika, 18 siswa suka IPA, dan 8 siswa suka keduanya. Banyak siswa yang tidak suka keduanya adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Kelompok yang seluruhnya merupakan besaran pokok dalam Satuan Internasional (SI) adalah ...', 'Panjang (meter), massa (kilogram), waktu (sekon), dan suhu (kelvin)', 'Luas (m2), massa (kg), kecepatan (m/s), dan gaya (newton)', 'Volume (m3), massa jenis (kg/m3), waktu (sekon), dan usaha (joule)', 'Gaya (newton), panjang (meter), tekanan (pascal), dan daya (watt)',
       'A', 37, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Panjang, massa, waktu, dan suhu adalah besaran pokok SI, sedangkan luas, volume, gaya, kecepatan, tekanan, dan daya termasuk besaran turunan.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Kelompok yang seluruhnya merupakan besaran pokok dalam Satuan Internasional (SI) adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Suhu ruang tercatat 45 derajat Celcius. Jika diukur memakai termometer skala Reamur, hasilnya menunjukkan ...', '25 derajat R', '36 derajat R', '56 derajat R', '81 derajat R',
       'B', 38, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Konversi Celcius ke Reamur adalah (4/5) x C = (4/5) x 45 = 4 x 9 = 36 derajat Reamur.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Suhu ruang tercatat 45 derajat Celcius. Jika diukur memakai termometer skala Reamur, hasilnya menunjukkan ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Kalor yang dibutuhkan untuk memanaskan 2 kg air (c = 4.200 J/kg.C) dari suhu 20 derajat C menjadi 70 derajat C adalah ...', '168.000 J', '210.000 J', '420.000 J', '588.000 J',
       'C', 39, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Q = m x c x delta_T = 2 x 4.200 x (70 - 20) = 8.400 x 50 = 420.000 J.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Kalor yang dibutuhkan untuk memanaskan 2 kg air (c = 4.200 J/kg.C) dari suhu 20 derajat C menjadi 70 derajat C adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Air yang diaduk dengan satu sendok gula hingga larut merata tanpa endapan termasuk golongan ...', 'Unsur tunggal', 'Campuran heterogen', 'Suspensi kasar', 'Campuran homogen (larutan)',
       'D', 40, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Larutan gula bercampur merata dalam satu fase sehingga tidak tampak batas antar zat penyusunnya (campuran homogen).'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Air yang diaduk dengan satu sendok gula hingga larut merata tanpa endapan termasuk golongan ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Sebuah segitiga siku-siku memiliki dua sisi penyiku sepanjang 9 cm dan 12 cm. Panjang sisi miring (hipotenusa) segitiga itu adalah ...', '21 cm', '15 cm', '18 cm', '13 cm',
       'B', 41, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'Dengan Teorema Pythagoras: c = sqrt(9^2 + 12^2) = sqrt(81 + 144) = sqrt(225) = 15 cm.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Sebuah segitiga siku-siku memiliki dua sisi penyiku sepanjang 9 cm dan 12 cm. Panjang sisi miring (hipotenusa) segitiga itu adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Diketahui fungsi linear f(x) = 3x - 7. Nilai dari f(5) adalah ...', '8', '15', '22', '-8',
       'A', 42, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'Substitusikan x = 5 ke dalam rumus: f(5) = 3(5) - 7 = 15 - 7 = 8.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Diketahui fungsi linear f(x) = 3x - 7. Nilai dari f(5) adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Harga 2 buku dan 3 pensil adalah Rp17.000, sedangkan harga 1 buku dan 1 pensil Rp7.000. Harga 1 buku dan 2 pensil adalah ...', 'Rp8.000', 'Rp9.000', 'Rp10.000', 'Rp11.000',
       'C', 43, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'Kalikan persamaan kedua dengan 2 menjadi 2B + 2P = 14.000. Kurangkan dari 2B + 3P = 17.000 didapat P = 3.000 dan B = 4.000. Jadi B + 2P = 4.000 + 6.000 = Rp10.000.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Harga 2 buku dan 3 pensil adalah Rp17.000, sedangkan harga 1 buku dan 1 pensil Rp7.000. Harga 1 buku dan 2 pensil adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Gradien (kemiringan) garis lurus yang melalui titik (2, 3) dan (6, 11) adalah ...', '1/2', '4', '8', '2',
       'D', 44, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'm = (y2 - y1) / (x2 - x1) = (11 - 3) / (6 - 2) = 8 / 4 = 2.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Gradien (kemiringan) garis lurus yang melalui titik (2, 3) dan (6, 11) adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Papan bidang miring sepanjang 4 meter dipakai menaikkan barang ke bak truk setinggi 1 meter. Keuntungan mekanis papan tersebut adalah ...', '4 kali', '3 kali', '5 kali', '1/4 kali',
       'A', 45, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Keuntungan mekanis bidang miring = panjang bidang (s) / tinggi (h) = 4 / 1 = 4 kali.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Papan bidang miring sepanjang 4 meter dipakai menaikkan barang ke bak truk setinggi 1 meter. Keuntungan mekanis papan tersebut adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Ikan berada pada kedalaman 2 meter di kolam air tawar (massa jenis air 1.000 kg/m3, g = 10 m/s2). Tekanan hidrostatisnya adalah ...', '2.000 Pa', '20.000 Pa', '5.000 Pa', '200 Pa',
       'B', 46, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Tekanan hidrostatis Ph = rho x g x h = 1.000 x 10 x 2 = 20.000 Pa.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Ikan berada pada kedalaman 2 meter di kolam air tawar (massa jenis air 1.000 kg/m3, g = 10 m/s2). Tekanan hidrostatisnya adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Suatu gelombang memiliki frekuensi 50 Hz dan panjang gelombang 0,6 meter. Cepat rambat gelombang tersebut adalah ...', '83,3 m/s', '50,6 m/s', '30 m/s', '300 m/s',
       'C', 47, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Gunakan rumus v = f x lambda = 50 Hz x 0,6 m = 30 m/s.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Suatu gelombang memiliki frekuensi 50 Hz dan panjang gelombang 0,6 meter. Cepat rambat gelombang tersebut adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Cermin cembung dipasang sebagai kaca spion kendaraan karena sifat bayangan yang selalu terbentuk adalah ...', 'Nyata, terbalik, dan diperbesar', 'Maya, terbalik, dan sama besar', 'Nyata, tegak, dan sama besar', 'Maya, tegak, dan diperkecil dengan area pandang luas',
       'D', 48, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Cermin cembung bersifat menyebarkan cahaya (divergen) dan menghasilkan bayangan maya, tegak, serta diperkecil sehingga sudut pandangnya lebar.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Cermin cembung dipasang sebagai kaca spion kendaraan karena sifat bayangan yang selalu terbentuk adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Nilai sederhana dari (2^5 x 2^3) / 2^4 adalah ...', '8', '16', '32', '4',
       'B', 49, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'Dengan sifat eksponen basis 2: 2^(5 + 3 - 4) = 2^4 = 16.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Nilai sederhana dari (2^5 x 2^3) / 2^4 adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Akar-akar penyelesaian persamaan kuadrat x^2 - 5x + 6 = 0 adalah ...', '2 dan 3', '-2 dan -3', '1 dan 6', '-1 dan 6',
       'A', 50, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'Faktorkan x^2 - 5x + 6 = (x - 2)(x - 3) = 0, sehingga akar-akarnya adalah x = 2 dan x = 3.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Akar-akar penyelesaian persamaan kuadrat x^2 - 5x + 6 = 0 adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Sebuah foto berukuran lebar 6 cm dan tinggi 9 cm diperbesar sebangun sehingga lebarnya menjadi 18 cm. Tinggi foto setelah diperbesar adalah ...', '18 cm', '21 cm', '27 cm', '36 cm',
       'C', 51, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'Faktor skala pembesaran = 18 / 6 = 3 kali. Maka tinggi baru = 9 x 3 = 27 cm.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Sebuah foto berukuran lebar 6 cm dan tinggi 9 cm diperbesar sebangun sehingga lebarnya menjadi 18 cm. Tinggi foto setelah diperbesar adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Sebuah kaleng berbentuk tabung berjari-jari 7 cm dan tinggi 10 cm (pi = 22/7). Volume kaleng tersebut adalah ...', '220 cm3', '440 cm3', '770 cm3', '1.540 cm3',
       'D', 52, (SELECT id FROM question_categories WHERE name = 'Matematika SMP' LIMIT 1), TRUE, 'Volume tabung = pi x r^2 x t = (22/7) x 7 x 7 x 10 = 154 x 10 = 1.540 cm3.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Sebuah kaleng berbentuk tabung berjari-jari 7 cm dan tinggi 10 cm (pi = 22/7). Volume kaleng tersebut adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Persilangan monohibrid dominan penuh antara dua tanaman heterozigot Mm x Mm menghasilkan perbandingan fenotipe F2 sebesar ...', '1 : 1', '1 : 2 : 1', '3 : 1', '9 : 3 : 3 : 1',
       'C', 53, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Pada persilangan Mm x Mm dihasilkan genotipe 1 MM : 2 Mm : 1 mm. Karena M dominan penuh terhadap m, perbandingan fenotipenya adalah 3 dominan : 1 resesif.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Persilangan monohibrid dominan penuh antara dua tanaman heterozigot Mm x Mm menghasilkan perbandingan fenotipe F2 sebesar ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Suatu penghantar dengan hambatan 12 ohm dialiri arus listrik sebesar 2 ampere. Besar beda potensial (tegangan) ujung-ujungnya adalah ...', '24 Volt', '6 Volt', '14 Volt', '10 Volt',
       'A', 54, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Berdasarkan Hukum Ohm V = I x R = 2 ampere x 12 ohm = 24 Volt.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Suatu penghantar dengan hambatan 12 ohm dialiri arus listrik sebesar 2 ampere. Besar beda potensial (tegangan) ujung-ujungnya adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Setrika berdaya 300 Watt digunakan selama 2 jam. Energi listrik yang dipakai dalam satuan kWh adalah ...', '600 kWh', '0,6 kWh', '6 kWh', '1,5 kWh',
       'B', 55, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Energi W = daya x waktu = 300 W x 2 jam = 600 Wh = 600 / 1.000 kWh = 0,6 kWh.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Setrika berdaya 300 Watt digunakan selama 2 jam. Energi listrik yang dipakai dalam satuan kWh adalah ...');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_answer, question_order, category_id, is_bank_question, explanation)
SELECT NULL, 'Ciri utama transformator step-down yang berfungsi menurunkan tegangan listrik AC adalah ...', 'Hanya bekerja memakai arus searah (DC)', 'Tegangan keluar selalu lebih besar daripada tegangan masuk', 'Jumlah lilitan sekunder lebih banyak daripada lilitan primer', 'Jumlah lilitan sekunder (Ns) lebih sedikit daripada lilitan primer (Np)',
       'D', 56, (SELECT id FROM question_categories WHERE name = 'IPA SMP' LIMIT 1), TRUE, 'Pada trafo berlaku Vp / Vs = Np / Ns. Agar tegangan keluar Vs lebih kecil (diturunkan), lilitan sekunder Ns harus lebih sedikit dari lilitan primer Np.'
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE is_bank_question = TRUE AND question_text = 'Ciri utama transformator step-down yang berfungsi menurunkan tegangan listrik AC adalah ...');
