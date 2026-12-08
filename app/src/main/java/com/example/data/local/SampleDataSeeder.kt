package com.example.data.local

import com.example.model.CognitiveLoad
import java.util.Calendar

object SampleDataSeeder {

    const val SAMPLE_MATERIAL_OOP = """Pemrograman Berorientasi Objek (OOP) adalah paradigma pemrograman yang menyusun kode berdasarkan 'objek' yang berisi data (atribut) dan perilaku (method). Empat pilar utama OOP meliputi:
1. Enkapsulasi: Membungkus data dan method dalam satu kelas serta membatasi akses langsung menggunakan access modifier (private, protected, public).
2. Pewarisan (Inheritance): Kemampuan kelas anak (subclass) mewarisi atribut dan method dari kelas induk (superclass) agar kode dapat digunakan ulang.
3. Polimorfisme: Kemampuan objek yang berbeda merespons pemanggilan method yang sama dengan perilaku yang berbeda (overriding dan overloading).
4. Abstraksi: Menyembunyikan detail implementasi yang rumit dan hanya menampilkan antarmuka penting melalui abstract class atau interface."""

    const val SAMPLE_MATERIAL_SRIWIJAYA = """Kerajaan Sriwijaya adalah kerajaan maritim bercorak Buddha terbesar di Nusantara yang berpusat di sekitar Palembang, Sumatera Selatan sejak abad ke-7 Masehi.
Faktor kejayaannya: letak strategis di jalur perdagangan Selat Malaka, armada laut yang kuat, serta menjadi pusat pendidikan agama Buddha (dibuktikan catatan I-Tsing dan prasasti Kedukan Bukit, Talang Tuo, dan Kota Kapur).
Sistem pemerintahan Sriwijaya berbentuk kedatuan dengan raja bergelar Dapunta Hyang Sri Jayanasa yang mengikat daerah taklukan melalui sumpah kesetiaan dan pengawasan jalur niaga maritim."""

    suspend fun seedIfNeeded(
        db: StudyDatabase,
        prefs: AppPreferencesManager,
        alreadySeeded: Boolean
    ) {
        if (alreadySeeded) return

        val now = System.currentTimeMillis()
        val initialTasks = listOf(
            TaskEntity(
                title = "Latihan Soal Turunan & Integral Parsial",
                subject = "Matematika",
                deadline = "Besok, 08:00",
                cognitiveLoad = CognitiveLoad.BERAT.name,
                aiPriorityRank = 1,
                aiReason = "Materi hitungan tinggi, paling efektif diselesaikan sebelum energi menurun.",
                createdAt = now - 3600_000L
            ),
            TaskEntity(
                title = "Rangkum Sistem Pernapasan & Enzim Pencernaan",
                subject = "Biologi",
                deadline = "Lusa, 13:00",
                cognitiveLoad = CognitiveLoad.SEDANG.name,
                aiPriorityRank = 2,
                aiReason = "Beban sedang yang cocok untuk pemetaan konsep dan catatan visual.",
                createdAt = now - 7200_000L
            ),
            TaskEntity(
                title = "Review 20 Kosakata Academic Writing",
                subject = "Bahasa Inggris",
                deadline = "Jumat, 10:00",
                cognitiveLoad = CognitiveLoad.RINGAN.name,
                aiPriorityRank = 3,
                aiReason = "Tugas ringan untuk menjaga momentum saat jeda atau baterai rendah.",
                createdAt = now - 10800_000L
            ),
            TaskEntity(
                title = "Analisis Rangkaian Listrik Hukum Kirchhoff",
                subject = "Fisika",
                deadline = "Sabtu, 09:00",
                cognitiveLoad = CognitiveLoad.BERAT.name,
                aiPriorityRank = 4,
                aiReason = "Memerlukan fokus analitis penuh untuk menyusun persamaan loop.",
                createdAt = now - 14400_000L
            )
        )
        db.taskDao().insertTasks(initialTasks)

        val deckId = db.flashcardDao().insertDeck(
            FlashcardDeckEntity(
                title = "4 Pilar OOP Dasar",
                subject = "Informatika",
                sourceText = SAMPLE_MATERIAL_OOP,
                lastQuizScore = 80,
                createdAt = now - 86_400_000L
            )
        )

        val initialCards = listOf(
            FlashcardEntity(
                deckId = deckId,
                front = "Apa fungsi utama Enkapsulasi dalam OOP?",
                back = "Melindungi data internal objek agar hanya bisa diakses atau diubah secara terkontrol melalui method tertentu (getter/setter).",
                masteryScore = 85,
                reviewCount = 3
            ),
            FlashcardEntity(
                deckId = deckId,
                front = "Bagaimana perbedaan Method Overloading dan Overriding?",
                back = "Overloading memiliki nama sama dengan parameter berbeda di kelas yang sama, sedangkan Overriding menimpa perilaku method induk di subclass.",
                masteryScore = 70,
                reviewCount = 2
            ),
            FlashcardEntity(
                deckId = deckId,
                front = "Mengapa Pewarisan (Inheritance) bermanfaat dalam proyek besar?",
                back = "Mengurangi duplikasi kode karena subclass dapat mewarisi dan memperluas atribut serta perilaku dari superclass.",
                masteryScore = 75,
                reviewCount = 2
            ),
            FlashcardEntity(
                deckId = deckId,
                front = "Apa tujuan Abstraksi menggunakan interface atau abstract class?",
                back = "Menyembunyikan kerumitan implementasi internal dan hanya mengekspos kontrak perilaku yang perlu diketahui pengguna kelas.",
                masteryScore = 60,
                reviewCount = 1
            ),
            FlashcardEntity(
                deckId = deckId,
                front = "Apa yang dimaksud dengan Polimorfisme?",
                back = "Kemampuan satu antarmuka atau tipe induk untuk merepresentasikan berbagai bentuk objek anak dengan perilaku spesifik masing-masing.",
                masteryScore = 80,
                reviewCount = 2
            )
        )
        db.flashcardDao().insertCards(initialCards)

        val initialQuestions = listOf(
            QuizQuestionEntity(
                deckId = deckId,
                question = "Mengapa atribut saldo pada kelas RekeningBank sebaiknya diberi modifier private?",
                optionA = "Agar program berjalan lebih cepat di CPU",
                optionB = "Agar perubahan saldo hanya terjadi lewat validasi method setor/tarik",
                optionC = "Agar kelas lain tidak perlu melakukan inheritance",
                optionD = "Agar memori RAM yang digunakan menjadi nol",
                correctIndex = 1,
                explanation = "Enkapsulasi melindungi integritas data sehingga perubahan nilai harus melewati logika validasi yang aman."
            ),
            QuizQuestionEntity(
                deckId = deckId,
                question = "Jika kelas Kucing dan Bebek sama-sama mewarisi kelas Hewan dan mengimplementasikan bersuara() secara berbeda, konsep apa yang terjadi?",
                optionA = "Abstraksi statis",
                optionB = "Enkapsulasi berlapis",
                optionC = "Polimorfisme melalui overriding",
                optionD = "Kompilasi ganda",
                correctIndex = 2,
                explanation = "Pemanggilan method yang sama menghasilkan suara berbeda sesuai tipe objek nyata adalah inti polimorfisme."
            ),
            QuizQuestionEntity(
                deckId = deckId,
                question = "Kapan sebaiknya menggunakan Interface daripada pewarisan kelas biasa?",
                optionA = "Saat kelas-kelas yang tidak berkerabat butuh kontrak kemampuan yang sama",
                optionB = "Saat tidak ingin menulis satu pun method",
                optionC = "Saat semua variabel bersifat global",
                optionD = "Hanya saat membuat aplikasi desktop",
                correctIndex = 0,
                explanation = "Interface mendefinisikan kontrak perilaku ('bisa melakukan apa') tanpa memaksa hierarki pewarisan tunggal."
            ),
            QuizQuestionEntity(
                deckId = deckId,
                question = "Apa risiko utama jika suatu subclass terlalu dalam dan kompleks dalam hierarki Inheritance?",
                optionA = "Kode menjadi lebih mudah diuji secara terpisah",
                optionB = "Ketergantungan tinggi (tight coupling) sehingga perubahan di induk memicu efek berantai",
                optionC = "Program otomatis menghapus atribut induk",
                optionD = "Tidak bisa membuat objek dari subclass",
                correctIndex = 1,
                explanation = "Hierarki pewarisan terlalu dalam membuat kelas anak rentan rusak ketika kelas induk diubah."
            ),
            QuizQuestionEntity(
                deckId = deckId,
                question = "Contoh nyata Abstraksi dalam kehidupan sehari-hari yang mirip konsep OOP adalah...",
                optionA = "Menghitung manual seluruh kabel di dalam mesin mobil setiap kali menyetir",
                optionB = "Menekan pedal gas dan memutar setir tanpa perlu tahu proses pembakaran silinder",
                optionC = "Membongkar blok mesin sebelum memarkir kendaraan",
                optionD = "Menyalin buku manual ke dalam catatan tangan",
                correctIndex = 1,
                explanation = "Abstraksi menyederhanakan interaksi kompleks menjadi kontrol penting di permukaan."
            )
        )
        db.flashcardDao().insertQuestions(initialQuestions)

        fun dayTimestamp(daysAgo: Int, hour: Int): Long {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            return cal.timeInMillis
        }

        val initialSessions = listOf(
            FocusSessionEntity(subject = "Matematika", minutes = 50, presetLabel = "50/10 Deep Work", completedAt = dayTimestamp(3, 19)),
            FocusSessionEntity(subject = "Informatika", minutes = 25, presetLabel = "25/5 Klasik", completedAt = dayTimestamp(3, 21)),
            FocusSessionEntity(subject = "Biologi", minutes = 25, presetLabel = "25/5 Klasik", completedAt = dayTimestamp(2, 16)),
            FocusSessionEntity(subject = "Fisika", minutes = 50, presetLabel = "50/10 Deep Work", completedAt = dayTimestamp(2, 20)),
            FocusSessionEntity(subject = "Informatika", minutes = 50, presetLabel = "50/10 Deep Work", completedAt = dayTimestamp(1, 18)),
            FocusSessionEntity(subject = "Matematika", minutes = 25, presetLabel = "25/5 Klasik", completedAt = dayTimestamp(1, 20)),
            FocusSessionEntity(subject = "Biologi", minutes = 25, presetLabel = "25/5 Klasik", completedAt = dayTimestamp(0, 9))
        )
        db.focusSessionDao().insertSessions(initialSessions)

        db.parkingLotDao().insertItem(
            ParkingLotEntity(
                text = "Beli pulpen gel baru & cek jadwal diskusi kelompok",
                convertedToTask = false,
                createdAt = now - 1800_000L
            )
        )

        db.tutorDao().insertMessage(
            TutorMessageEntity(
                isFromUser = false,
                text = "Halo! Aku Tutor Socratic StudyPulse. Kirimkan soal yang bikin bingung atau foto catatan soalmu. Aku tidak akan langsung membocorkan jawaban akhir, tapi kita pecahkan langkah demi langkah sampai kamu benar-benar paham!",
                timestamp = now - 60_000L
            )
        )

        prefs.markSeeded()
    }
}
