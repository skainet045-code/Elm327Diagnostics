package com.example.elmdiag.data

/**
 * Global vehicle identity presets for the garage.
 *
 * Model lists are representative, not exhaustive production registries. A make/model match
 * never implies ECU protocol support: generic OBD-II and vehicle-specific diagnostics are
 * tracked independently and require actual ECU identification and validation.
 */
data class GlobalMakeProfile(
    val name: String,
    val country: String,
    val region: String,
    val models: List<String>,
    val aliases: List<String> = emptyList()
) {
    fun matches(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        val exactIdentityMatch = name.equals(q, ignoreCase = true) ||
            aliases.any { it.equals(q, ignoreCase = true) }
        if (exactIdentityMatch) return true

        // Avoid noisy one-character substring matches (e.g. model "3" matching
        // every model containing that digit). Exact short model names remain searchable.
        val partialMatchAllowed = q.length >= 2
        return (partialMatchAllowed && (
            name.contains(q, ignoreCase = true) ||
                country.contains(q, ignoreCase = true) ||
                aliases.any { it.contains(q, ignoreCase = true) } ||
                models.any { it.contains(q, ignoreCase = true) }
        )) || models.any { it.equals(q, ignoreCase = true) }
    }
}

object GlobalVehicleCatalog {
    val makes: List<GlobalMakeProfile> = listOf(
        GlobalMakeProfile("LADA / ВАЗ", "Россия", "Европа", listOf("Granta", "Vesta", "Niva Legend", "Niva Travel", "Largus", "XRAY", "Kalina", "Priora", "Samara", "2101–2107"), listOf("АвтоВАЗ", "VAZ")),
        GlobalMakeProfile("ГАЗ", "Россия", "Европа", listOf("Volga 3110", "Volga 31105", "Gazelle", "Gazelle NEXT", "Sobol", "Valdai", "Sadko")),
        GlobalMakeProfile("УАЗ", "Россия", "Европа", listOf("Patriot", "Pickup", "Hunter", "Profi", "SGR / Bukhanka")),
        GlobalMakeProfile("ЗАЗ", "Украина", "Европа", listOf("Sens", "Chance", "Vida", "Forza")),
        GlobalMakeProfile("Москвич", "Россия", "Европа", listOf("3", "3e", "6", "8")),
        GlobalMakeProfile("Аурус", "Россия", "Европа", listOf("Senat", "Komendant", "Arsenal")),
        GlobalMakeProfile("Эволют", "Россия", "Европа", listOf("i-PRO", "i-JOY", "i-SKY", "i-JET")),
        GlobalMakeProfile("Соллерс", "Россия", "Европа", listOf("Atlant", "Argo", "ST6", "ST8")),
        GlobalMakeProfile("Toyota", "Япония", "Азия", listOf("Corolla", "Camry", "RAV4", "Land Cruiser", "Hilux", "Yaris", "Prius", "C-HR", "Highlander", "Supra"), listOf("Тойота")),
        GlobalMakeProfile("Lexus", "Япония", "Азия", listOf("ES", "IS", "LS", "RX", "NX", "GX", "LX", "UX", "LC"), listOf("Лексус")),
        GlobalMakeProfile("Honda", "Япония", "Азия", listOf("Civic", "Accord", "CR-V", "HR-V", "Pilot", "Jazz", "Fit", "City", "ZR-V"), listOf("Хонда")),
        GlobalMakeProfile("Acura", "Япония", "Азия", listOf("Integra", "TLX", "RDX", "MDX", "NSX")),
        GlobalMakeProfile("Nissan", "Япония", "Азия", listOf("Qashqai", "X-Trail", "Juke", "Pathfinder", "Patrol", "Navara", "Leaf", "Ariya", "Altima", "Sentra"), listOf("Ниссан")),
        GlobalMakeProfile("Infiniti", "Япония", "Азия", listOf("Q50", "QX50", "QX55", "QX60", "QX80")),
        GlobalMakeProfile("Mazda", "Япония", "Азия", listOf("Mazda2", "Mazda3", "Mazda6", "CX-3", "CX-30", "CX-5", "CX-60", "CX-90", "MX-5")),
        GlobalMakeProfile("Mitsubishi", "Япония", "Азия", listOf("Lancer", "ASX", "Outlander", "Pajero", "Eclipse Cross", "L200", "Space Star")),
        GlobalMakeProfile("Subaru", "Япония", "Азия", listOf("Impreza", "Legacy", "Forester", "Outback", "XV / Crosstrek", "WRX", "BRZ", "Solterra")),
        GlobalMakeProfile("Suzuki", "Япония", "Азия", listOf("Swift", "Vitara", "S-Cross", "Jimny", "Ignis", "Across")),
        GlobalMakeProfile("Isuzu", "Япония", "Азия", listOf("D-Max", "MU-X", "N-Series")),
        GlobalMakeProfile("Daihatsu", "Япония", "Азия", listOf("Terios", "Rocky", "Sirion", "Move", "Tanto")),
        GlobalMakeProfile("Mitsubishi Fuso", "Япония", "Азия", listOf("Canter", "Fighter", "Super Great")),
        GlobalMakeProfile("Hyundai", "Южная Корея", "Азия", listOf("Solaris", "Elantra", "Sonata", "Tucson", "Santa Fe", "Kona", "Creta", "Palisade", "i30", "Ioniq 5", "Ioniq 6"), listOf("Хёндэ")),
        GlobalMakeProfile("Kia", "Южная Корея", "Азия", listOf("Rio", "Ceed", "K5 / Optima", "Sportage", "Sorento", "Seltos", "Telluride", "EV6", "EV9", "Picanto"), listOf("Киа")),
        GlobalMakeProfile("Genesis", "Южная Корея", "Азия", listOf("G70", "G80", "G90", "GV60", "GV70", "GV80")),
        GlobalMakeProfile("KGM / SsangYong", "Южная Корея", "Азия", listOf("Tivoli", "Korando", "Torres", "Rexton", "Musso"), listOf("SsangYong", "СсангЙонг")),
        GlobalMakeProfile("Daewoo", "Южная Корея", "Азия", listOf("Matiz", "Nexia", "Lanos", "Leganza", "Gentra"), listOf("Дэу")),
        GlobalMakeProfile("BYD", "Китай", "Азия", listOf("Dolphin", "Atto 3 / Yuan Plus", "Seal", "Seal U", "Han", "Tang", "Song Plus", "Qin Plus", "Seagull"), listOf("Build Your Dreams")),
        GlobalMakeProfile("Geely", "Китай", "Азия", listOf("Coolray", "Atlas", "Monjaro", "Tugella", "Emgrand", "Preface", "Geometry C", "Galaxy E5")),
        GlobalMakeProfile("Chery", "Китай", "Азия", listOf("Tiggo 4", "Tiggo 7", "Tiggo 8", "Arrizo 8", "Omoda C5", "Jaecoo J7")),
        GlobalMakeProfile("Exeed", "Китай", "Азия", listOf("LX", "TXL", "VX", "RX", "ES"), listOf("Эксид")),
        GlobalMakeProfile("Omoda", "Китай", "Азия", listOf("C5", "C7", "S5"), listOf("Омода")),
        GlobalMakeProfile("Lifan", "Китай", "Азия", listOf("Solano", "X60", "X50", "Myway", "Murman", "Smily"), listOf("Лифан")),
        GlobalMakeProfile("Ravon", "Узбекистан", "Азия", listOf("R2", "R3 Nexia", "R4", "Gentra"), listOf("Равон")),
        GlobalMakeProfile("КАМАЗ", "Россия", "Европа", listOf("5490", "54901 K5", "6520", "65115", "43118", "НЕФАЗ", "Компасс"), listOf("KAMAZ")),
        GlobalMakeProfile("ЯМЗ", "Россия", "Европа", listOf("530", "534", "536", "650", "656", "658"), listOf("Ярославский моторный завод")),
        GlobalMakeProfile("Cummins", "США", "Северная Америка", listOf("ISF 2.8", "ISF 3.8", "ISB 6.7", "ISL", "X12", "X15"), listOf("Камминз")),
        GlobalMakeProfile("Haval", "Китай", "Азия", listOf("Jolion", "F7", "F7x", "Dargo", "H6", "H9", "H3", "H5")),
        GlobalMakeProfile("Great Wall", "Китай", "Азия", listOf("Poer", "Wingle", "Cannon", "Tank 300", "Tank 500"), listOf("GWM")),
        GlobalMakeProfile("Changan", "Китай", "Азия", listOf("CS35 Plus", "CS55 Plus", "CS75 Plus", "UNI-T", "UNI-K", "Eado", "Deepal S07")),
        GlobalMakeProfile("HONGQI", "Китай", "Азия", listOf("H5", "H6", "H9", "HS3", "HS5", "E-HS9")),
        GlobalMakeProfile("NIO", "Китай", "Азия", listOf("ET5", "ET7", "EL6", "EL7", "EL8", "ES6", "ES8")),
        GlobalMakeProfile("XPeng", "Китай", "Азия", listOf("G6", "G9", "P5", "P7", "X9"), listOf("Xiaopeng")),
        GlobalMakeProfile("Li Auto", "Китай", "Азия", listOf("L6", "L7", "L8", "L9", "MEGA"), listOf("Li Xiang")),
        GlobalMakeProfile("Zeekr", "Китай", "Азия", listOf("001", "007", "009", "X", "7X", "Mix")),
        GlobalMakeProfile("Lynk & Co", "Китай / Швеция", "Азия", listOf("01", "02", "03", "05", "06", "08", "09")),
        GlobalMakeProfile("SAIC / Maxus", "Китай", "Азия", listOf("D90", "G10", "G50", "Mifa 9", "T60", "T90", "Deliver 9"), listOf("Maxus", "LDV")),
        GlobalMakeProfile("MG", "Китай / Великобритания", "Азия", listOf("MG3", "MG4", "MG5", "ZS", "HS", "Marvel R", "Cyberster"), listOf("Morris Garages")),
        GlobalMakeProfile("GAC / Trumpchi", "Китай", "Азия", listOf("GS3", "GS4", "GS8", "Empow", "Aion Y", "Aion S")),
        GlobalMakeProfile("Dongfeng", "Китай", "Азия", listOf("Aeolus", "Forthing T5", "Voyah Free", "Voyah Dream", "M-Hero 917")),
        GlobalMakeProfile("FAW / Bestune", "Китай", "Азия", listOf("T55", "T77", "T90", "B70", "B50", "Hongqi H5")),
        GlobalMakeProfile("JAC", "Китай", "Азия", listOf("J7", "JS4", "JS6", "T6", "T8", "T9", "iEV7S")),
        GlobalMakeProfile("BAIC", "Китай", "Азия", listOf("X35", "X55", "X7", "BJ40", "BJ60")),
        GlobalMakeProfile("Wuling", "Китай", "Азия", listOf("Hongguang Mini EV", "Bingo", "Air EV", "Almaz")),
        GlobalMakeProfile("Leapmotor", "Китай", "Азия", listOf("T03", "C10", "C11", "C16", "B10")),
        GlobalMakeProfile("TANK", "Китай", "Азия", listOf("300", "400", "500", "700")),
        GlobalMakeProfile("Avatr", "Китай", "Азия", listOf("06", "07", "11", "12")),
        GlobalMakeProfile("Seres / AITO", "Китай", "Азия", listOf("M5", "M7", "M9", "SF5"), listOf("Huawei AITO")),
        GlobalMakeProfile("VinFast", "Вьетнам", "Азия", listOf("VF 3", "VF 5", "VF 6", "VF 7", "VF 8", "VF 9")),
        GlobalMakeProfile("Tata", "Индия", "Азия", listOf("Tiago", "Tigor", "Punch", "Nexon", "Harrier", "Safari", "Curvv")),
        GlobalMakeProfile("Mahindra", "Индия", "Азия", listOf("Thar", "Scorpio", "XUV300", "XUV 3XO", "XUV700", "BE 6", "XEV 9e")),
        GlobalMakeProfile("Maruti Suzuki", "Индия", "Азия", listOf("Swift", "Baleno", "Brezza", "Fronx", "Dzire", "Ertiga", "Jimny"), listOf("Maruti")),
        GlobalMakeProfile("Proton", "Малайзия", "Азия", listOf("Saga", "Persona", "Iriz", "X50", "X70", "X90")),
        GlobalMakeProfile("Perodua", "Малайзия", "Азия", listOf("Axia", "Bezza", "Myvi", "Ativa", "Alza")),
        GlobalMakeProfile("Ford", "США", "Северная Америка", listOf("Fiesta", "Focus", "Mondeo / Fusion", "Mustang", "Kuga / Escape", "Explorer", "Edge", "F-150", "Ranger", "Bronco", "Transit"), listOf("Форд")),
        GlobalMakeProfile("Lincoln", "США", "Северная Америка", listOf("Corsair", "Nautilus", "Aviator", "Navigator")),
        GlobalMakeProfile("Chevrolet", "США", "Северная Америка", listOf("Spark", "Aveo", "Cruze", "Malibu", "Camaro", "Corvette", "Equinox", "Traverse", "Tahoe", "Silverado"), listOf("Шевроле")),
        GlobalMakeProfile("GMC", "США", "Северная Америка", listOf("Terrain", "Acadia", "Yukon", "Canyon", "Sierra", "Hummer EV")),
        GlobalMakeProfile("Cadillac", "США", "Северная Америка", listOf("CT4", "CT5", "XT4", "XT5", "XT6", "Escalade", "Lyriq", "Optiq")),
        GlobalMakeProfile("Buick", "США", "Северная Америка", listOf("Encore", "Envision", "Enclave", "Regal", "LaCrosse")),
        GlobalMakeProfile("Chrysler", "США", "Северная Америка", listOf("300", "Pacifica", "Voyager")),
        GlobalMakeProfile("Dodge", "США", "Северная Америка", listOf("Charger", "Challenger", "Durango", "Hornet", "Journey")),
        GlobalMakeProfile("Jeep", "США", "Северная Америка", listOf("Renegade", "Compass", "Cherokee", "Grand Cherokee", "Wrangler", "Gladiator", "Wagoneer"), listOf("Джип")),
        GlobalMakeProfile("RAM", "США", "Северная Америка", listOf("1500", "2500", "3500", "ProMaster")),
        GlobalMakeProfile("Tesla", "США", "Северная Америка", listOf("Model S", "Model 3", "Model X", "Model Y", "Cybertruck")),
        GlobalMakeProfile("Rivian", "США", "Северная Америка", listOf("R1T", "R1S", "EDV")),
        GlobalMakeProfile("Lucid", "США", "Северная Америка", listOf("Air", "Gravity")),
        GlobalMakeProfile("Buick", "США", "Северная Америка", listOf("Encore GX", "Envista")),
        GlobalMakeProfile("Volkswagen", "Германия", "Европа", listOf("Polo", "Golf", "Passat", "Jetta", "Tiguan", "T-Roc", "Touareg", "ID.3", "ID.4", "ID.7", "Caddy", "Transporter"), listOf("VW", "Фольксваген")),
        GlobalMakeProfile("Audi", "Германия", "Европа", listOf("A1", "A3", "A4", "A5", "A6", "A7", "A8", "Q2", "Q3", "Q5", "Q7", "Q8", "e-tron"), listOf("Ауди")),
        GlobalMakeProfile("BMW", "Германия", "Европа", listOf("1 Series", "2 Series", "3 Series", "4 Series", "5 Series", "7 Series", "X1", "X3", "X5", "X7", "i4", "iX"), listOf("БМВ")),
        GlobalMakeProfile("MINI", "Великобритания", "Европа", listOf("Cooper", "Clubman", "Countryman", "Aceman")),
        GlobalMakeProfile("Mercedes-Benz", "Германия", "Европа", listOf("A-Class", "C-Class", "E-Class", "S-Class", "CLA", "GLA", "GLC", "GLE", "GLS", "G-Class", "V-Class", "Sprinter", "EQA", "EQE", "EQS"), listOf("Mercedes", "Мерседес")),
        GlobalMakeProfile("Smart", "Германия / Китай", "Европа", listOf("fortwo", "forfour", "#1", "#3", "#5")),
        GlobalMakeProfile("Opel", "Германия", "Европа", listOf("Corsa", "Astra", "Insignia", "Mokka", "Crossland", "Grandland", "Frontera", "Zafira"), listOf("Опель")),
        GlobalMakeProfile("Porsche", "Германия", "Европа", listOf("911", "718 Cayman", "718 Boxster", "Panamera", "Macan", "Cayenne", "Taycan")),
        GlobalMakeProfile("Maybach", "Германия", "Европа", listOf("S-Class Maybach", "GLS Maybach")),
        GlobalMakeProfile("Skoda", "Чехия", "Европа", listOf("Fabia", "Scala", "Octavia", "Superb", "Kamiq", "Karoq", "Kodiaq", "Enyaq"), listOf("Škoda", "Шкода")),
        GlobalMakeProfile("SEAT", "Испания", "Европа", listOf("Ibiza", "Leon", "Arona", "Ateca", "Tarraco")),
        GlobalMakeProfile("CUPRA", "Испания", "Европа", listOf("Born", "Formentor", "Leon", "Ateca", "Tavascan")),
        GlobalMakeProfile("Renault", "Франция", "Европа", listOf("Clio", "Megane", "Captur", "Arkana", "Austral", "Koleos", "Duster", "Logan", "Sandero", "Kangoo", "Trafic"), listOf("Рено")),
        GlobalMakeProfile("Dacia", "Румыния", "Европа", listOf("Logan", "Sandero", "Duster", "Jogger", "Spring", "Bigster")),
        GlobalMakeProfile("Peugeot", "Франция", "Европа", listOf("208", "308", "408", "508", "2008", "3008", "5008", "Rifter", "Expert"), listOf("Пежо")),
        GlobalMakeProfile("Citroën", "Франция", "Европа", listOf("C3", "C4", "C5 X", "C5 Aircross", "Berlingo", "SpaceTourer"), listOf("Citroen", "Ситроен")),
        GlobalMakeProfile("DS Automobiles", "Франция", "Европа", listOf("DS 3", "DS 4", "DS 7", "DS 9")),
        GlobalMakeProfile("Fiat", "Италия", "Европа", listOf("500", "500e", "Panda", "Tipo", "Punto", "500X", "Doblo", "Ducato"), listOf("Фиат")),
        GlobalMakeProfile("Alfa Romeo", "Италия", "Европа", listOf("Giulia", "Stelvio", "Tonale", "Junior", "Giulietta")),
        GlobalMakeProfile("Lancia", "Италия", "Европа", listOf("Ypsilon", "Delta", "Thema")),
        GlobalMakeProfile("Maserati", "Италия", "Европа", listOf("Ghibli", "Quattroporte", "Levante", "Grecale", "GranTurismo")),
        GlobalMakeProfile("Ferrari", "Италия", "Европа", listOf("Roma", "296", "SF90", "Purosangue", "812", "F8")),
        GlobalMakeProfile("Lamborghini", "Италия", "Европа", listOf("Huracán", "Revuelto", "Urus", "Aventador")),
        GlobalMakeProfile("Pagani", "Италия", "Европа", listOf("Huayra", "Utopia", "Zonda")),
        GlobalMakeProfile("Bugatti", "Франция", "Европа", listOf("Chiron", "Divo", "Tourbillon", "Veyron")),
        GlobalMakeProfile("Aston Martin", "Великобритания", "Европа", listOf("Vantage", "DB12", "DBX", "Vanquish")),
        GlobalMakeProfile("Bentley", "Великобритания", "Европа", listOf("Continental GT", "Flying Spur", "Bentayga")),
        GlobalMakeProfile("Rolls-Royce", "Великобритания", "Европа", listOf("Ghost", "Phantom", "Cullinan", "Spectre")),
        GlobalMakeProfile("Jaguar", "Великобритания", "Европа", listOf("XE", "XF", "F-Pace", "E-Pace", "I-Pace", "F-Type")),
        GlobalMakeProfile("Land Rover", "Великобритания", "Европа", listOf("Defender", "Discovery", "Discovery Sport", "Range Rover", "Range Rover Sport", "Range Rover Evoque", "Range Rover Velar"), listOf("Range Rover")),
        GlobalMakeProfile("Volvo", "Швеция", "Европа", listOf("S60", "S90", "V60", "V90", "XC40", "XC60", "XC90", "EX30", "EX90"), listOf("Вольво")),
        GlobalMakeProfile("Polestar", "Швеция", "Европа", listOf("Polestar 2", "Polestar 3", "Polestar 4")),
        GlobalMakeProfile("Saab", "Швеция", "Европа", listOf("9-3", "9-5", "900", "9000")),
        GlobalMakeProfile("Koenigsegg", "Швеция", "Европа", listOf("Jesko", "Gemera", "Regera", "CC850")),
        GlobalMakeProfile("Iveco", "Италия", "Европа", listOf("Daily", "Eurocargo", "S-Way", "T-Way")),
        GlobalMakeProfile("MAN", "Германия", "Европа", listOf("TGE", "TGL", "TGM", "TGX", "TGS")),
        GlobalMakeProfile("Scania", "Швеция", "Европа", listOf("P-Series", "G-Series", "R-Series", "S-Series")),
        GlobalMakeProfile("DAF", "Нидерланды", "Европа", listOf("LF", "XB", "XD", "XF", "XG", "XG+")),
        GlobalMakeProfile("Renault Trucks", "Франция", "Европа", listOf("Master", "D", "C", "T", "K")),
        GlobalMakeProfile("Volvo Trucks", "Швеция", "Европа", listOf("FL", "FE", "FM", "FH", "FMX", "VNL")),
        GlobalMakeProfile("Foton", "Китай", "Азия", listOf("Tunland", "Aumark", "Auman", "View")),
        GlobalMakeProfile("JMC", "Китай", "Азия", listOf("Vigus", "Grand Avenue", "Baodian")),
        GlobalMakeProfile("Roewe", "Китай", "Азия", listOf("i5", "i6 MAX", "RX5", "RX9", "D7")),
        GlobalMakeProfile("Baojun", "Китай", "Азия", listOf("Yep", "KiWi EV", "510", "530")),
        GlobalMakeProfile("Skywell", "Китай", "Азия", listOf("ET5", "HT-i")),
        GlobalMakeProfile("Karry", "Китай", "Азия", listOf("Dolphin", "Youyou", "K60")),
        GlobalMakeProfile("Aixam", "Франция", "Европа", listOf("City", "Coupe", "Crossline", "e-City")),
        GlobalMakeProfile("Microcar", "Франция", "Европа", listOf("M.Go", "Dué", "M.Cross")),
        GlobalMakeProfile("Abarth", "Италия", "Европа", listOf("595", "695", "500e")),
        GlobalMakeProfile("Dodge Ram", "США", "Северная Америка", listOf("Ramcharger", "Dakota")),
        GlobalMakeProfile("Holden", "Австралия", "Океания", listOf("Commodore", "Cruze", "Colorado", "Captiva")),
        GlobalMakeProfile("HSV", "Австралия", "Океания", listOf("GTS", "Maloo", "Colorado SportsCat")),
        GlobalMakeProfile("Ford Australia", "Австралия", "Океания", listOf("Falcon", "Territory", "Ranger")),
        GlobalMakeProfile("Prodrive", "Австралия", "Океания", listOf("P25")),
        GlobalMakeProfile("Mahindra", "Индия", "Азия", listOf("Bolero", "Scorpio N", "XUV 3XO")),
        GlobalMakeProfile("Ashok Leyland", "Индия", "Азия", listOf("Dost", "Bada Dost", "Partner", "Captain")),
        GlobalMakeProfile("Force Motors", "Индия", "Азия", listOf("Gurkha", "Trax", "Traveller")),
        GlobalMakeProfile("Troller", "Бразилия", "Южная Америка", listOf("T4")),
        GlobalMakeProfile("Agrale", "Бразилия", "Южная Америка", listOf("Marruá", "A8700")),
        GlobalMakeProfile("Rimac", "Хорватия", "Европа", listOf("Nevera")),
        GlobalMakeProfile("Denza", "Китай", "Азия", listOf("D9", "N7", "N8", "Z9 GT")),
        GlobalMakeProfile("Fisker", "США", "Северная Америка", listOf("Ocean", "Karma")),
        GlobalMakeProfile("Karma", "США", "Северная Америка", listOf("Revero", "GS-6")),
        GlobalMakeProfile("Faraday Future", "США", "Северная Америка", listOf("FF 91"))
    ).groupBy { it.name.trim().lowercase() }.values.map { profiles ->
        val first = profiles.first()
        first.copy(
            models = profiles.flatMap { it.models }.distinct(),
            aliases = profiles.flatMap { it.aliases }.distinct()
        )
    }

    val popularMakes: List<GlobalMakeProfile> = makes.filter {
        it.name in setOf("Toyota", "Volkswagen", "BMW", "Mercedes-Benz", "Hyundai", "Kia",
            "Nissan", "Honda", "Ford", "Chevrolet", "Renault", "Skoda", "Audi", "LADA / ВАЗ",
            "Geely", "Chery", "Haval", "Exeed", "Omoda", "Lifan", "Ravon", "BYD", "Tesla", "Mazda", "Mitsubishi", "Subaru",
            "Volvo", "Porsche", "КАМАЗ", "ЯМЗ", "Cummins")
    }

    fun search(query: String): List<GlobalMakeProfile> =
        if (query.isBlank()) popularMakes else makes.filter { it.matches(query) }

    fun findMake(query: String): GlobalMakeProfile? =
        makes.firstOrNull { it.matches(query) && (it.name.equals(query.trim(), true) || it.aliases.any { a -> a.equals(query.trim(), true) }) }

    fun modelsFor(make: String): List<String> {
        val query = make.trim()
        if (query.isEmpty()) return emptyList()
        return makes.firstOrNull { profile ->
            profile.name.equals(query, ignoreCase = true) ||
                profile.aliases.any { it.equals(query, ignoreCase = true) }
        }?.models.orEmpty()
    }
}
