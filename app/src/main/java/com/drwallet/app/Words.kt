package com.drwallet.app

/**
 * Indian English, Hinglish and Hindi words for everyday spending.
 * A value like "Personal|Personal Care|Other" means: use the first category the person actually has.
 */
object Words {
    val expense: Map<String, String> = HashMap<String, String>().apply {
        fun add(cat: String, words: String) {
            words.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { put(it, cat) }
        }
        add(
            "Food",
            "chai, chaay, chay, cha, tea, coffee, coffe, kaafi, kofi, cappuccino, latte, samosa, kachori, momos, momo, dosa, idli, uttapam, " +
                "vada, vadapav, vada pav, vada paav, wada pav, pav, bhaji, pav bhaji, pavbhaji, chole bhature, chole, bhature, chhole, biryani, biriyani, " +
                "pulao, thali, maggi, noodles, paratha, parantha, roti, chapati, naan, sabzi, sabji, subzi, dal, daal, rice, chawal, paneer, dahi, " +
                "lassi, chaas, chhaas, doodh, milk, juice, shake, cold drink, colddrink, coldrink, pepsi, coke, thums up, sprite, soda, nimbu pani, " +
                "snacks, snack, nashta, nasta, naashta, khana, khaana, bhojan, lunch, dinner, breakfast, brunch, tiffin, mess, canteen, pizza, burger, " +
                "sandwich, fries, pasta, roll, rolls, egg roll, anda, egg, eggs, chicken, mutton, fish, golgappa, gol gappa, panipuri, pani puri, puchka, " +
                "chaat, bhel, jalebi, mithai, sweets, sweet, laddu, ice cream, icecream, kulfi, gola, pakora, pakoda, pakode, restaurant, hotel, dhaba, " +
                "zomato, swiggy, eatsure, cafe, bakery, cake, biscuit, namkeen, chips, kurkure, fruits, fruit, phal, vegetables, veggies, sabziyan, " +
                "dry fruits, masala, food, ration, party food, treat, " +
                "चाय, कॉफी, समोसा, वड़ा पाव, खाना, नाश्ता, दूध, पानी पूरी, बिरयानी, पराठा, थाली, मिठाई, दही, लस्सी"
        )
        add(
            "Travel",
            "petrol, patrol, petrole, diesel, disel, cng, fuel, gas, ola, uber, rapido, auto, rickshaw, riksha, rikshaw, cab, taxi, metro, bus, " +
                "train, railway, rail, irctc, flight, parking, fastag, fast tag, toll, bike service, car service, bike, car, scooty, scooter, mechanic, " +
                "puncture, tyre, tire, ticket, redbus, red bus, ride, travel, yatra, safar, fare, auto fare, bus fare, local train, " +
                "पेट्रोल, डीजल, ऑटो, टैक्सी, किराया बस, टिकट"
        )
        add(
            "Bills",
            "bijli, bijli bill, bijlee, electricity, light bill, light, paani, pani bill, water bill, water, internet, wifi, wi-fi, broadband, " +
                "recharge, mobile recharge, jio, airtel, vi, vodafone, bsnl, dth, tata sky, tatasky, dish tv, cylinder, gas cylinder, lpg, bill, emi, " +
                "insurance, premium, subscription, netflix, spotify, hotstar, prime, youtube premium, maid, bai, kaam wali, cleaning, house help, " +
                "society, maintenance, newspaper, akhbar, credit card bill, loan, phone bill, " +
                "बिजली, बिल, रिचार्ज, पानी बिल, सिलेंडर"
        )
        add(
            "Shopping",
            "shopping, kirana, kiraana, grocery, groceries, dmart, d-mart, d mart, blinkit, zepto, bigbasket, big basket, instamart, jiomart, amazon, " +
                "flipkart, myntra, meesho, ajio, nykaa, clothes, cloth, kapde, kapda, kapde, shirt, jeans, tshirt, t-shirt, kurta, saree, dress, shoes, " +
                "joote, jute, chappal, sandal, electronics, charger, earphones, headphones, laptop, watch, bag, cosmetics, makeup, furniture, bartan, " +
                "gift, tohfa, " +
                "किराना, कपड़े, जूते, शॉपिंग"
        )
        add(
            "Health",
            "medicine, medicines, dawai, dawa, davai, dwai, doctor, dr, pharmacy, medical, medical store, chemist, hospital, clinic, dentist, " +
                "lab test, test, checkup, check up, injection, tablet, syrup, apollo, physio, " +
                "दवाई, दवा, डॉक्टर, अस्पताल"
        )
        add("Rent", "rent, kiraya, kiraaya, house rent, room rent, flat rent, pg, hostel, किराया, मकान किराया")
        add(
            "Personal|Personal Care|Lifestyle|Other",
            "haircut, hair cut, salon, parlour, parlor, beauty parlour, spa, massage, grooming, shaving, " +
                "gym, gym fee, yoga, movie, movies, cinema, film, pvr, inox, bookmyshow, game, games, party, outing, picnic, trip"
        )
        // the small categories (used when the person has them, otherwise the major one)
        add("Milk|Food", "milk, doodh, dudh, दूध")
        add("Tea & Coffee|Food", "chai, chaay, chay, cha, tea, coffee, coffe, kaafi, kofi, cappuccino, latte, चाय, कॉफी")
        add("Snacks|Food", "snacks, snack, samosa, kachori, momos, momo, vada, vadapav, vada pav, vada paav, wada pav, pav bhaji, pavbhaji, golgappa, gol gappa, panipuri, pani puri, puchka, chaat, bhel, pakora, pakoda, pakode, chips, kurkure, namkeen, biscuit, fries, nashta, nasta, समोसा, वड़ा पाव")
        add("Eating Out|Food", "restaurant, dhaba, zomato, swiggy, eatsure, cafe, pizza, burger, party food, treat, brunch")
        add("Fruits & Veggies|Food", "fruits, fruit, phal, vegetables, veggies, sabzi, sabji, subzi, sabziyan")
        add("Sweets|Food", "mithai, sweets, sweet, laddu, jalebi, ice cream, icecream, kulfi, cake, मिठाई")
        add("Fuel & CNG|Transport|Travel", "petrol, patrol, petrole, diesel, disel, cng, fuel, gas, पेट्रोल, डीजल")
        add("Auto & Cab|Transport|Travel", "ola, uber, rapido, auto, rickshaw, riksha, rikshaw, cab, taxi, ride, auto fare, ऑटो, टैक्सी")
        add("Metro & Bus|Transport|Travel", "metro, bus, bus fare, local train, fare")
        add("Train Tickets|Travel|Transport", "train, railway, rail, irctc, train ticket, ticket, redbus, red bus")
        add("Parking & Toll|Transport|Travel", "parking, fastag, fast tag, toll")
        add("Vehicle Service|Transport|Travel", "bike service, car service, mechanic, puncture, tyre, tire, bike, car, scooty, scooter")
        add("Trip|Travel", "trip, yatra, safar, travel, tour")
        add("Camping|Travel", "camping, camp, trek, trekking")
        add("Hotel Stay|Travel", "stay, resort, homestay, airbnb, oyo")
        add("Flights|Travel", "flight, flights, airfare")
        add("Electricity|Bills", "bijli, bijli bill, bijlee, electricity, light bill, light, बिजली")
        add("Water|Bills", "paani, pani bill, water bill, water, पानी बिल")
        add("Internet & WiFi|Bills", "internet, wifi, wi-fi, broadband")
        add("Mobile Recharge|Bills", "recharge, mobile recharge, jio, airtel, vi, vodafone, bsnl, phone bill, रिचार्ज")
        add("Gas Cylinder|Bills", "cylinder, gas cylinder, lpg, सिलेंडर")
        add("Subscriptions|Bills", "netflix, spotify, hotstar, prime, youtube premium, subscription, dth, tata sky, tatasky, dish tv")
        add("Groceries|Shopping", "grocery, groceries, kirana, kiraana, dmart, d-mart, d mart, blinkit, zepto, bigbasket, big basket, instamart, jiomart, किराना")
        add("Clothes|Shopping", "clothes, cloth, kapde, kapda, shirt, jeans, tshirt, t-shirt, kurta, saree, dress, shoes, joote, jute, chappal, sandal, कपड़े, जूते")
        add("Electronics|Shopping", "electronics, charger, earphones, headphones, laptop")
        add("Gift Items|Shopping", "gift, tohfa")
        add("Medicine|Health", "medicine, medicines, dawai, dawa, davai, dwai, pharmacy, medical store, medical, chemist, tablet, syrup, injection, दवाई, दवा")
        add("Doctor|Health", "doctor, dr, clinic, hospital, dentist, checkup, check up, lab test, test, apollo, physio, डॉक्टर, अस्पताल")
        add("Gym|Health|Personal|Personal Care|Other", "gym, gym fee, yoga")
        add("Split", "split, bill split")
    }

    val income: Map<String, String> = HashMap<String, String>().apply {
        fun add(cat: String, words: String) {
            words.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { put(it, cat) }
        }
        add("Salary", "salary, salry, tankhwah, tankhah, tankha, pagar, pagaar, vetan, payroll, stipend, वेतन, तनख्वाह, सैलरी")
        add("Freelance", "freelance, freelancing, project payment, client payment, consulting")
        add("Business", "business, dukaan, dukan, dhandha, vyapar, sales, sale, shop income")
        add("Interest", "interest, byaj, byaaj, dividend, ब्याज")
        add("Cashback", "cashback, cash back, reward, rewards")
        add("Gifts", "gift, tohfa, shagun, eidi, birthday money, gift money, शगुन")
        add("Bonus|Salary|Other Income", "bonus, incentive")
        add("Shop Sales|Business", "dukaan, dukan, dhandha, vyapar, sales, sale, shop income")
        add("Savings Interest|Interest", "interest, byaj, byaaj, ब्याज")
        add("Other Income", "refund, received, credited, mila, mile, mili, aaya, aaye, paise mile, wapas, udhaar wapas, उधार वापस, मिले")
    }

    /** Words that make a typed line an income. */
    val incomeSignals: Set<String> = setOf(
        "salary", "salry", "income", "received", "credited", "refund", "cashback", "bonus", "interest", "freelance", "earned",
        "mila", "mile", "mili", "aaya", "aaye", "tankhwah", "tankhah", "pagar", "pagaar", "vetan", "payroll", "stipend",
        "dividend", "byaj", "byaaj", "wapas"
    )

    fun norm(text: String): String =
        text.lowercase().replace(Regex("[^a-z0-9\\u0900-\\u097F ]"), " ").trim().replace(Regex("\\s+"), " ")

    private fun close(a: String, b: String): Boolean {
        if (a == b) return true
        if (Math.abs(a.length - b.length) > 1) return false
        var i = 0
        var j = 0
        var diff = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                i++
                j++
            } else {
                diff++
                if (diff > 1) return false
                if (a.length > b.length) i++ else if (b.length > a.length) j++ else {
                    i++
                    j++
                }
            }
        }
        diff += (a.length - i) + (b.length - j)
        return diff <= 1
    }

    /** The value of the best matching word or phrase in [text], or null. */
    fun find(text: String, map: Map<String, String>): String? {
        val n = norm(text)
        if (n.isEmpty()) return null
        val padded = " $n "
        val keys = map.keys.sortedByDescending { it.length }
        for (k in keys) {
            if (k.contains(' ') && padded.contains(" " + norm(k) + " ")) return map[k]
        }
        val tokens = n.split(" ").filter { it.isNotEmpty() }
        for (t in tokens) {
            val v = map[t]
            if (v != null) return v
        }
        for (t in tokens) {
            if (t.length < 5) continue
            for (k in keys) {
                if (!k.contains(' ') && k.length >= 5 && close(t, k)) return map[k]
            }
        }
        return null
    }

    fun isIncome(text: String): Boolean {
        val n = norm(text)
        if (n.contains("paise mile") || n.contains("payment received")) return true
        return n.split(" ").any { it in incomeSignals }
    }

    /** Picks the first name in "A|B|C" that the person really has. */
    fun resolve(cats: List<Category>, value: String?): String? {
        if (value == null) return null
        for (name in value.split("|")) {
            val hit = cats.firstOrNull { it.name.equals(name, ignoreCase = true) }
            if (hit != null) return hit.name
        }
        return null
    }
}

/** A category suggestion for typed words, or null when nothing fits. Never guesses an unrelated category. */
fun suggestCategory(d: AppData, text: String, income: Boolean): String? {
    val type = if (income) "income" else "expense"
    val cats = d.categories.filter { it.type == type }
    val lower = " " + Words.norm(text) + " "
    val byName = cats.firstOrNull { c -> c.name.length > 2 && lower.contains(" " + Words.norm(c.name) + " ") }
    if (byName != null) return byName.name
    return Words.resolve(cats, Words.find(text, if (income) Words.income else Words.expense))
}
