package com.example.data

object SukawangiStaffDirectory {
    val defaultDivisions: List<String> = listOf(
        "Semua",
        "Pimpinan & Kesekretariatan",
        "Keuangan",
        "TU & Umum",
        "Perencanaan",
        "Pemerintahan",
        "Kesejahteraan",
        "Pelayanan",
        "Trantib & Teknis",
        "Dusun I (RW 001-002)",
        "Dusun II (RW 003-004)",
        "Dusun III (RW 005-006)",
        "Lain-lain"
    )

    val defaultStaff: List<VillageStaff> = listOf(
        // Pimpinan & Kesekretariatan
        VillageStaff("p001", "3216000000000001", "H. ROYADI SOPIYAN S.E. M.M", "Kepala Desa", "Pimpinan & Kesekretariatan"),
        VillageStaff("p002", "3216000000000002", "SUGIHARTO", "Sekretaris Desa", "Pimpinan & Kesekretariatan"),
        VillageStaff("p003", "3216000000000003", "AMAS ARAYANI", "Bendahara Desa", "Pimpinan & Kesekretariatan"),
        VillageStaff("p004", "3216000000000004", "MARYONO", "Operator Pendukung / IT", "Pimpinan & Kesekretariatan"),
        VillageStaff("p005", "3216000000000005", "KARYONO", "Staff Operator", "Pimpinan & Kesekretariatan"),

        // Keuangan
        VillageStaff("p006", "3216000000000006", "JAMILA ROFIKOH", "Kaur Keuangan", "Keuangan"),
        VillageStaff("p007", "3216000000000005", "SOMAD WIJAYA", "Staf Keuangan", "Keuangan"),
        VillageStaff("p008", "3216000000000006", "GONIH", "Staf Keuangan", "Keuangan"),
        VillageStaff("p009", "3216000000000005", "TAUDIN", "Staf Keuangan", "Keuangan"),
        VillageStaff("p010", "3216000000000006", "MANTO PATEK", "Staf Keuangan", "Keuangan"),
        VillageStaff("p011", "3216000000000005", "KOSIM BEDOS", "Staf Keuangan", "Keuangan"),
        VillageStaff("p012", "3216000000000006", "KARNA", "Staf Keuangan", "Keuangan"),

        // TU & Umum
        VillageStaff("p013", "3216000000000005", "AZHAR MIFTACH ALFARIZ", "Kaur Tata Usaha & Umum", "TU & Umum"),
        VillageStaff("p014", "3216000000000006", "LIMIN", "Staf Kaur TU & Umum", "TU & Umum"),
        VillageStaff("p015", "3216000000000005", "SANEN", "Staf Kaur TU & Umum", "TU & Umum"),
        VillageStaff("p016", "3216000000000006", "INDA BACEK", "Staf Kaur TU & Umum", "TU & Umum"),
        VillageStaff("p017", "3216000000000005", "JANIN", "Staf Kaur TU & Umum", "TU & Umum"),
        VillageStaff("p018", "3216000000000006", "NIIN", "Staf Kaur TU & Umum", "TU & Umum"),
        VillageStaff("p019", "3216000000000005", "SAMIN", "Staf Kaur TU & Umum", "TU & Umum"),

        // Perencanaan
        VillageStaff("p020", "3216000000000006", "MARPINDU", "Kaur Perencanaan", "Perencanaan"),
        VillageStaff("p021", "3216000000000005", "SAEPUDIN", "Staf Kaur Perencanaan", "Perencanaan"),
        VillageStaff("p022", "3216000000000006", "MAMAN", "Staf Kaur Perencanaan", "Perencanaan"),
        VillageStaff("p023", "3216000000000005", "SUKIRMAN / CIBOK", "Staf Kaur Perencanaan", "Perencanaan"),
        VillageStaff("p024", "3216000000000006", "NAIBIH", "Staf Kaur Perencanaan", "Perencanaan"),
        VillageStaff("p025", "3216000000000005", "BENGKIH", "Staf Kaur Perencanaan", "Perencanaan"),
        VillageStaff("p026", "3216000000000006", "IRMA. K", "Staf Kaur Perencanaan", "Perencanaan"),

        // Pemerintahan
        VillageStaff("p027", "3216000000000005", "MUNAN SUPRIYANTO", "Kasi Pemerintahan", "Pemerintahan"),
        VillageStaff("p028", "3216000000000006", "ISHADI KUNTOMO", "Staf Kasi Pemerintahan", "Pemerintahan"),
        VillageStaff("p029", "3216000000000005", "ROJALI", "Staf Kasi Pemerintahan", "Pemerintahan"),
        VillageStaff("p030", "3216000000000006", "SARIPUDIN", "Staf Kasi Pemerintahan", "Pemerintahan"),
        VillageStaff("p031", "3216000000000005", "YARPAN", "Staf Kasi Pemerintahan", "Pemerintahan"),
        VillageStaff("p032", "3216000000000006", "MARDA", "Staf Kasi Pemerintahan", "Pemerintahan"),
        VillageStaff("p033", "3216000000000005", "MURSIN", "Staf Kasi Pemerintahan", "Pemerintahan"),

        // Kesejahteraan
        VillageStaff("p034", "3216000000000006", "AMHAD RUYANI", "Kasi Kesejahteraan", "Kesejahteraan"),
        VillageStaff("p035", "3216000000000005", "TRENALDI PRAMUDIYA", "Staf Kasi Kesejahteraan", "Kesejahteraan"),
        VillageStaff("p036", "3216000000000006", "NAWAHI", "Staf Kasi Kesejahteraan", "Kesejahteraan"),
        VillageStaff("p037", "3216000000000005", "SIIN SUPRIYADI", "Staf Kasi Kesejahteraan", "Kesejahteraan"),
        VillageStaff("p038", "3216000000000006", "ROHIMUDIN", "Staf Kasi Kesejahteraan", "Kesejahteraan"),
        VillageStaff("p039", "3216000000000005", "MURGONO", "Staf Kasi Kesejahteraan", "Kesejahteraan"),
        VillageStaff("p040", "3216000000000006", "OSIN", "Staf Kasi Kesejahteraan", "Kesejahteraan"),

        // Pelayanan
        VillageStaff("p041", "3216000000000005", "ROMAIN", "Kasi Pelayanan", "Pelayanan"),
        VillageStaff("p042", "3216000000000006", "MINTO", "Staf Kasi Pelayanan", "Pelayanan"),
        VillageStaff("p043", "3216000000000005", "IRYANIH", "Staf Kasi Pelayanan", "Pelayanan"),
        VillageStaff("p044", "3216000000000006", "GANTIR", "Staf Kasi Pelayanan", "Pelayanan"),
        VillageStaff("p045", "3216000000000005", "LISAH", "Staf Kasi Pelayanan", "Pelayanan"),
        VillageStaff("p046", "3216000000000006", "RIZAL", "Staf Kasi Pelayanan", "Pelayanan"),
        VillageStaff("p047", "3216000000000005", "H. ZAENUDIN SUTRISNO", "Staf Kasi Pelayanan", "Pelayanan"),

        // Trantib & Teknis
        VillageStaff("p048", "3216000000000006", "M. LUKMAN", "Kaur Trantib", "Trantib & Teknis"),
        VillageStaff("p049", "3216000000000005", "MARYADI", "Staf Trantib", "Trantib & Teknis"),
        VillageStaff("p050", "3216000000000006", "MAMAN / CEMPLO", "Staf Trantib", "Trantib & Teknis"),
        VillageStaff("p051", "3216000000000005", "ALDO SUPARDI", "Staf Trantib", "Trantib & Teknis"),
        VillageStaff("p052", "3216000000000006", "M. NEMIN", "Staf Trantib", "Trantib & Teknis"),
        VillageStaff("p053", "3216000000000005", "SADIH HERDIAN", "Staf Trantib", "Trantib & Teknis"),
        VillageStaff("p054", "3216000000000006", "SAHRONI HIDAYAT", "Staf Trantib", "Trantib & Teknis"),
        VillageStaff("p055", "3216000000000005", "MURDAN", "UPAS", "Trantib & Teknis"),
        VillageStaff("p056", "3216000000000006", "NAYUNG", "ULU - ULU", "Trantib & Teknis"),

        // Dusun I (RW 001 - RW 002)
        VillageStaff("p057", "3216000000000005", "KAMBA", "Kepala Dusun I", "Dusun I (RW 001-002)"),
        VillageStaff("p058", "3216000000000006", "NUSNADI", "WAKIL KADUS", "Dusun I (RW 001-002)"),
        VillageStaff("p059", "3216000000000005", "H. DARMA", "WAKIL KADUS", "Dusun I (RW 001-002)"),
        VillageStaff("p060", "3216000000000006", "MANTO", "RW 001", "Dusun I (RW 001-002)"),
        VillageStaff("p061", "3216000000000005", "NAWAN", "Ketua RT 001 /001", "Dusun I (RW 001-002)"),
        VillageStaff("p062", "3216000000000006", "ASMAD", "Ketua RT 002/001", "Dusun I (RW 001-002)"),
        VillageStaff("p063", "3216000000000005", "MASDI", "Ketua RT 003/001", "Dusun I (RW 001-002)"),
        VillageStaff("p064", "3216000000000006", "SUGITO", "RW 002", "Dusun I (RW 001-002)"),
        VillageStaff("p065", "3216000000000005", "ISKANDAR MALIK", "WAKIL RW", "Dusun I (RW 001-002)"),
        VillageStaff("p066", "3216000000000006", "SUPARMAN", "Ketua RT 001/002", "Dusun I (RW 001-002)"),
        VillageStaff("p067", "3216000000000005", "NAMBRI", "WAKIL RT", "Dusun I (RW 001-002)"),
        VillageStaff("p068", "3216000000000006", "ADE PRANA", "Staf RT", "Dusun I (RW 001-002)"),
        VillageStaff("p069", "3216000000000005", "SLAMET RIADI", "Ketua RT 002/002", "Dusun I (RW 001-002)"),
        VillageStaff("p070", "3216000000000006", "KARDI", "WAKIL RT", "Dusun I (RW 001-002)"),
        VillageStaff("p071", "3216000000000005", "ANIN", "Staf RT", "Dusun I (RW 001-002)"),
        VillageStaff("p072", "3216000000000006", "SUCIPNO", "Ketua RT 003/002", "Dusun I (RW 001-002)"),
        VillageStaff("p073", "3216000000000005", "NADIH", "WAKIL RT", "Dusun I (RW 001-002)"),
        VillageStaff("p074", "3216000000000006", "SUBUR WINANTO", "Staf RT", "Dusun I (RW 001-002)"),

        // Dusun II (RW 003 - RW 004)
        VillageStaff("p075", "3216000000000005", "SARMAN", "Kepala Dusun II", "Dusun II (RW 003-004)"),
        VillageStaff("p076", "3216000000000006", "ALEX", "WAKIL KADUS", "Dusun II (RW 003-004)"),
        VillageStaff("p077", "3216000000000005", "SUBUR", "WAKIL KADUS", "Dusun II (RW 003-004)"),
        VillageStaff("p078", "3216000000000006", "M. ALI", "RW 003", "Dusun II (RW 003-004)"),
        VillageStaff("p079", "3216000000000005", "YADA", "WAKIL RW 003", "Dusun II (RW 003-004)"),
        VillageStaff("p080", "3216000000000006", "SARDIN", "RT 001/RW 003", "Dusun II (RW 003-004)"),
        VillageStaff("p081", "3216000000000005", "DARMAWANSYA", "RT 002/RW 003", "Dusun II (RW 003-004)"),
        VillageStaff("p082", "3216000000000006", "ENDANG", "RT 003/RW 003", "Dusun II (RW 003-004)"),
        VillageStaff("p083", "3216000000000005", "WANDI", "RW 004", "Dusun II (RW 003-004)"),
        VillageStaff("p084", "3216000000000006", "SANDA SAPUTRA", "WAKIL RW 004", "Dusun II (RW 003-004)"),
        VillageStaff("p085", "3216000000000005", "IKBAL", "Ketua RT 001/004", "Dusun II (RW 003-004)"),

        // Dusun III (RW 005 - RW 006)
        VillageStaff("p086", "3216000000000006", "DIMAN", "Kepala Dusun III", "Dusun III (RW 005-006)"),
        VillageStaff("p087", "3216000000000005", "NEMIN", "WAKIL KADUS", "Dusun III (RW 005-006)"),
        VillageStaff("p088", "3216000000000006", "RIKY SUBAGIO", "WAKIL KADUS", "Dusun III (RW 005-006)"),
        VillageStaff("p089", "3216000000000005", "M. KISAN", "RW 005", "Dusun III (RW 005-006)"),
        VillageStaff("p090", "3216000000000006", "NIPIN", "RT 001/ RW 005", "Dusun III (RW 005-006)"),
        VillageStaff("p091", "3216000000000005", "SADIH", "RT 002/ RW 005", "Dusun III (RW 005-006)"),
        VillageStaff("p092", "3216000000000006", "MISRA", "RT 003 / RW 005", "Dusun III (RW 005-006)"),
        VillageStaff("p093", "3216000000000005", "SARBINI", "RW 006", "Dusun III (RW 005-006)"),
        VillageStaff("p094", "3216000000000006", "ARYA", "RT 001/RW 006", "Dusun III (RW 005-006)"),
        VillageStaff("p095", "3216000000000005", "MULYADI", "RT 002/RW 006", "Dusun III (RW 005-006)")
    )
}
