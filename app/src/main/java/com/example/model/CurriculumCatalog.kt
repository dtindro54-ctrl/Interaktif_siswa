package com.example.model

data class QuizQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val funFact: String
)

data class LearningModule(
    val id: String,
    val title: String,
    val subtitle: String,
    val ageRange: String,
    val badgeId: String,
    val accentColorHex: Long,
    val questions: List<QuizQuestion>
)

object CurriculumCatalog {
    val modules: List<LearningModule> = listOf(
        LearningModule(
            id = "math",
            title = "Matematika Seru",
            subtitle = "Berhitung cepat, bentuk geometri & teka-teki angka",
            ageRange = "6 - 12 Tahun",
            badgeId = "math_master",
            accentColorHex = 0xFFFF6B2C,
            questions = listOf(
                QuizQuestion(
                    id = "m1",
                    prompt = "Raka memiliki 3 kotak kelereng. Setiap kotak berisi 8 kelereng. Berapa jumlah semua kelereng Raka?",
                    options = listOf("21 kelereng", "24 kelereng", "26 kelereng", "18 kelereng"),
                    correctIndex = 1,
                    funFact = "Perkalian adalah penjumlahan berulang: 8 + 8 + 8 = 24!"
                ),
                QuizQuestion(
                    id = "m2",
                    prompt = "Bangun datar manakah yang memiliki 4 sisi sama panjang dan 4 sudut siku-siku?",
                    options = listOf("Segitiga", "Persegi", "Trapesium", "Lingkaran"),
                    correctIndex = 1,
                    funFact = "Persegi memiliki 4 sisi sama panjang dan 4 sudut 90 derajat yang simetris!"
                ),
                QuizQuestion(
                    id = "m3",
                    prompt = "Jika sebuah kue dipotong menjadi 4 bagian sama besar lalu kamu makan 1 bagian, pecahan yang kamu makan adalah...",
                    options = listOf("1/2", "1/3", "1/4", "3/4"),
                    correctIndex = 2,
                    funFact = "1 dari 4 bagian sama besar ditulis 1/4 (seperempat)!"
                ),
                QuizQuestion(
                    id = "m4",
                    prompt = "Berapakah hasil dari 45 + 37?",
                    options = listOf("72", "82", "84", "92"),
                    correctIndex = 1,
                    funFact = "Trik cepat: 45 + 30 = 75, lalu 75 + 7 = 82!"
                ),
                QuizQuestion(
                    id = "m5",
                    prompt = "Jam menunjukkan pukul 14.30. Tiga puluh menit kemudian pukul berapa?",
                    options = listOf("14.50", "15.00", "15.15", "15.30"),
                    correctIndex = 1,
                    funFact = "Satu jam terdiri dari 60 menit, jadi 30 menit + 30 menit genap menjadi pukul 15.00!"
                ),
                QuizQuestion(
                    id = "m6",
                    prompt = "Ibu membeli 36 stroberi dan membagikannya rata kepada 6 anak. Tiap anak mendapat berapa stroberi?",
                    options = listOf("5 buah", "6 buah", "7 buah", "8 buah"),
                    correctIndex = 1,
                    funFact = "36 dibagi 6 sama dengan 6, karena 6 × 6 = 36!"
                )
            )
        ),
        LearningModule(
            id = "science",
            title = "Sains & Alam",
            subtitle = "Tata surya, hewan unik, tumbuhan & energi bumi",
            ageRange = "6 - 12 Tahun",
            badgeId = "science_explorer",
            accentColorHex = 0xFF0096A6,
            questions = listOf(
                QuizQuestion(
                    id = "s1",
                    prompt = "Planet manakah yang dikenal sebagai Planet Merah di tata surya kita?",
                    options = listOf("Venus", "Mars", "Jupiter", "Saturnus"),
                    correctIndex = 1,
                    funFact = "Mars tampak merah karena permukaannya banyak mengandung debu besi berkarat!"
                ),
                QuizQuestion(
                    id = "s2",
                    prompt = "Proses tumbuhan membuat makanannya sendiri dengan bantuan sinar matahari disebut...",
                    options = listOf("Respirasi", "Fotosintesis", "Evaporasi", "Metamorfosis"),
                    correctIndex = 1,
                    funFact = "Selama fotosintesis, tumbuhan juga menghasilkan oksigen segar untuk kita bernapas!"
                ),
                QuizQuestion(
                    id = "s3",
                    prompt = "Hewan manakah yang mengalami metamorfosis sempurna dari telur → ulat → kepompong → dewasa?",
                    options = listOf("Kucing", "Kupu-kupu", "Ayam", "Ikan mas"),
                    correctIndex = 1,
                    funFact = "Kupu-kupu berubah bentuk luar biasa di dalam kepompong (pupa)!"
                ),
                QuizQuestion(
                    id = "s4",
                    prompt = "Sumber energi panas dan cahaya terbesar bagi bumi adalah...",
                    options = listOf("Bulan", "Matahari", "Bintang Utara", "Awan"),
                    correctIndex = 1,
                    funFact = "Cahaya matahari menempuh jarak 150 juta km ke bumi hanya dalam 8 menit!"
                ),
                QuizQuestion(
                    id = "s5",
                    prompt = "Air yang dipanaskan terus-menerus hingga mendidih akan berubah wujud menjadi...",
                    options = listOf("Es batu", "Uap air (gas)", "Pasir", "Kristal"),
                    correctIndex = 1,
                    funFact = "Perubahan air cair menjadi gas uap disebut menguap (evaporasi)!"
                ),
                QuizQuestion(
                    id = "s6",
                    prompt = "Bagian tumbuhan yang bertugas menyerap air dan mineral dari dalam tanah adalah...",
                    options = listOf("Daun", "Bunga", "Akar", "Buah"),
                    correctIndex = 2,
                    funFact = "Akar juga menahan tumbuhan agar berdiri kokoh saat tertiup angin kencang!"
                )
            )
        ),
        LearningModule(
            id = "language",
            title = "Bahasa & Cerita",
            subtitle = "Kosakata seru, peribahasa & keterampilan membaca",
            ageRange = "6 - 12 Tahun",
            badgeId = "language_star",
            accentColorHex = 0xFF1EB980,
            questions = listOf(
                QuizQuestion(
                    id = "b1",
                    prompt = "Apa arti peribahasa 'Rajin pangkal pandai'?",
                    options = listOf(
                        "Tidur siang membuat pintar",
                        "Orang yang tekun belajar akan menjadi pintar",
                        "Bermain sepanjang hari tanpa istirahat",
                        "Membeli banyak buku baru"
                    ),
                    correctIndex = 1,
                    funFact = "Kebiasaan belajar sedikit demi sedikit setiap hari membuat otak makin kuat!"
                ),
                QuizQuestion(
                    id = "b2",
                    prompt = "Lawan kata (antonim) dari kata 'berani' adalah...",
                    options = listOf("Gagah", "Penakut", "Cepat", "Tinggi"),
                    correctIndex = 1,
                    funFact = "Antonim adalah dua kata yang memiliki makna berlawanan!"
                ),
                QuizQuestion(
                    id = "b3",
                    prompt = "Kalimat tanya selalu diakhiri dengan tanda baca...",
                    options = listOf("Tanda titik (.)", "Tanda seru (!)", "Tanda tanya (?)", "Tanda koma (,)"),
                    correctIndex = 2,
                    funFact = "Kata tanya seperti Apa, Siapa, Kapan, Di mana, Mengapa, dan Bagaimana memakai tanda (?)!"
                ),
                QuizQuestion(
                    id = "b4",
                    prompt = "Persamaan kata (sinonim) dari kata 'gembira' adalah...",
                    options = listOf("Sedih", "Senang", "Marah", "Lelah"),
                    correctIndex = 1,
                    funFact = "Sinonim memperkaya cerita agar tidak mengulang kata yang sama terus-menerus!"
                ),
                QuizQuestion(
                    id = "b5",
                    prompt = "Dalam cerita dongeng 'Si Kancil', hewan Kancil terkenal memiliki sifat...",
                    options = listOf("Cerdik", "Pemalas", "Pemarah", "Sombong"),
                    correctIndex = 0,
                    funFact = "Dongeng fabel memakai tokoh hewan untuk mengajarkan pesan moral yang bijak!"
                ),
                QuizQuestion(
                    id = "b6",
                    prompt = "Manakah penulisan kata baku yang benar?",
                    options = listOf("Aktifitas", "Aktivitas", "Aktipitas", "Aktivytas"),
                    correctIndex = 1,
                    funFact = "Menurut KBBI, kata baku yang tepat adalah 'aktivitas' dengan huruf 'v'!"
                )
            )
        ),
        LearningModule(
            id = "world",
            title = "Nusantara & Dunia",
            subtitle = "Budaya Indonesia, geografi & keajaiban dunia",
            ageRange = "7 - 12 Tahun",
            badgeId = "nusantara_hero",
            accentColorHex = 0xFFEF476F,
            questions = listOf(
                QuizQuestion(
                    id = "w1",
                    prompt = "Alat musik tradisional Angklung yang terbuat dari bambu berasal dari provinsi...",
                    options = listOf("Bali", "Jawa Barat", "Sumatera Barat", "Papua"),
                    correctIndex = 1,
                    funFact = "Angklung diakui UNESCO sebagai Warisan Budaya Takbenda Dunia sejak 2010!"
                ),
                QuizQuestion(
                    id = "w2",
                    prompt = "Komodo, kadal purba terbesar di dunia, hidup alami di provinsi...",
                    options = listOf("Nusa Tenggara Timur", "Kalimantan Tengah", "Riau", "Banten"),
                    correctIndex = 0,
                    funFact = "Taman Nasional Komodo di NTT terkenal hingga ke seluruh penjuru dunia!"
                ),
                QuizQuestion(
                    id = "w3",
                    prompt = "Semboyan negara Indonesia 'Bhinneka Tunggal Ika' artinya...",
                    options = listOf(
                        "Bersatu kita teguh",
                        "Berbeda-beda tetapi tetap satu jua",
                        "Maju terus pantang mundur",
                        "Gotong royong bersama"
                    ),
                    correctIndex = 1,
                    funFact = "Indonesia memiliki lebih dari 17.000 pulau dan ratusan bahasa daerah yang bersatu!"
                ),
                QuizQuestion(
                    id = "w4",
                    prompt = "Candi Buddha terbesar di dunia yang berada di Magelang, Jawa Tengah adalah...",
                    options = listOf("Candi Prambanan", "Candi Borobudur", "Candi Mendut", "Candi Muaro Jambi"),
                    correctIndex = 1,
                    funFact = "Candi Borobudur memiliki 2.672 panel relief indah dan 504 arca Buddha!"
                ),
                QuizQuestion(
                    id = "w5",
                    prompt = "Benua terbesar di planet Bumi tempat negara Indonesia berada adalah...",
                    options = listOf("Eropa", "Afrika", "Asia", "Australia"),
                    correctIndex = 2,
                    funFact = "Benua Asia adalah rumah bagi lebih dari setengah populasi manusia di bumi!"
                ),
                QuizQuestion(
                    id = "w6",
                    prompt = "Tari Kecak yang terkenal dengan seruan 'cak-cak-cak' berasal dari pulau...",
                    options = listOf("Sumatera", "Sulawesi", "Bali", "Lombok"),
                    correctIndex = 2,
                    funFact = "Tari Kecak dimainkan puluhan penari yang duduk melingkar tanpa alat musik!"
                )
            )
        ),
        LearningModule(
            id = "logic",
            title = "Logika & Koding Cilik",
            subtitle = "Pola cerdas, algoritma dasar & pemecahan masalah",
            ageRange = "7 - 12 Tahun",
            badgeId = "logic_architect",
            accentColorHex = 0xFF5E60CE,
            questions = listOf(
                QuizQuestion(
                    id = "l1",
                    prompt = "Lanjutkan pola angka berikut: 2, 4, 8, 16, ... Angka berikutnya adalah?",
                    options = listOf("20", "24", "32", "30"),
                    correctIndex = 2,
                    funFact = "Setiap angka dikalikan 2! Pola perkalian ganda ini sering dipakai di dunia komputer!"
                ),
                QuizQuestion(
                    id = "l2",
                    prompt = "Robot cilik menghadap Utara. Ia berputar ke kanan (90°) sebanyak 2 kali. Sekarang robot menghadap...",
                    options = listOf("Timur", "Selatan", "Barat", "Utara"),
                    correctIndex = 1,
                    funFact = "Putar kanan pertama ke Timur, putar kanan kedua menghadap Selatan (180°)!"
                ),
                QuizQuestion(
                    id = "l3",
                    prompt = "Urutan langkah-langkah teratur untuk menyelesaikan suatu tugas dalam pemrograman disebut...",
                    options = listOf("Algoritma", "Baterai", "Layar", "Kamera"),
                    correctIndex = 0,
                    funFact = "Bahkan resep membuat nasi goreng adalah sebuah algoritma di kehidupan nyata!"
                ),
                QuizQuestion(
                    id = "l4",
                    prompt = "Jika 'JIKA hujan MAKA bawa payung', dan hari ini sedang hujan, tindakan yang benar adalah...",
                    options = listOf("Tinggalkan payung", "Bawa payung", "Pakai kacamata renang", "Tidak keluar rumah selamanya"),
                    correctIndex = 1,
                    funFact = "Logika JIKA-MAKA (IF-THEN) adalah otak pengambil keputusan dalam game dan aplikasi!"
                ),
                QuizQuestion(
                    id = "l5",
                    prompt = "Pola warna lampu: Merah, Biru, Kuning, Merah, Biru, Kuning, Merah, ... Warna berikutnya adalah?",
                    options = listOf("Merah", "Biru", "Kuning", "Hijau"),
                    correctIndex = 1,
                    funFact = "Mengenali pola berulang (looping) membantu programmer menulis kode lebih singkat!"
                ),
                QuizQuestion(
                    id = "l6",
                    prompt = "Sandi rahasia menggeser huruf maju 1 langkah (A→B, B→C). Kata 'API' berubah menjadi...",
                    options = listOf("BQJ", "BOH", "CPJ", "AQJ"),
                    correctIndex = 0,
                    funFact = "A→B, P→Q, I→J menghasilkan BQJ! Ini disebut Sandi Caesar dalam kriptografi!"
                )
            )
        )
    )

    fun findModule(moduleId: String): LearningModule =
        modules.firstOrNull { it.id == moduleId } ?: modules.first()
}
