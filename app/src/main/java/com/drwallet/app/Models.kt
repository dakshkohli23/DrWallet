package com.drwallet.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

const val DAY_MS = 24L * 60L * 60L * 1000L

// =====================================================
// Currencies (code | symbol | name | country)
// =====================================================
data class Currency(val code: String, val symbol: String, val name: String, val country: String)

private val currencyRaw = listOf(
    "INR|₹|Indian Rupee|India", "USD|\$|US Dollar|United States", "EUR|€|Euro|Eurozone",
    "GBP|£|British Pound|United Kingdom", "JPY|¥|Japanese Yen|Japan", "CNY|CN¥|Chinese Yuan|China",
    "AED|AED |UAE Dirham|United Arab Emirates", "SAR|SAR |Saudi Riyal|Saudi Arabia",
    "QAR|QAR |Qatari Riyal|Qatar", "KWD|KWD |Kuwaiti Dinar|Kuwait", "BHD|BHD |Bahraini Dinar|Bahrain",
    "OMR|OMR |Omani Rial|Oman", "CAD|C\$|Canadian Dollar|Canada", "AUD|A\$|Australian Dollar|Australia",
    "NZD|NZ\$|New Zealand Dollar|New Zealand", "SGD|S\$|Singapore Dollar|Singapore",
    "HKD|HK\$|Hong Kong Dollar|Hong Kong", "CHF|CHF |Swiss Franc|Switzerland",
    "SEK|kr |Swedish Krona|Sweden", "NOK|kr |Norwegian Krone|Norway", "DKK|kr |Danish Krone|Denmark",
    "ISK|kr |Icelandic Krona|Iceland", "PLN|zł |Polish Zloty|Poland", "CZK|Kč |Czech Koruna|Czechia",
    "HUF|Ft |Hungarian Forint|Hungary", "RON|lei |Romanian Leu|Romania", "BGN|лв |Bulgarian Lev|Bulgaria",
    "RUB|₽|Russian Ruble|Russia", "UAH|₴|Ukrainian Hryvnia|Ukraine", "TRY|₺|Turkish Lira|Turkey",
    "ILS|₪|Israeli Shekel|Israel", "EGP|E£|Egyptian Pound|Egypt", "ZAR|R |South African Rand|South Africa",
    "NGN|₦|Nigerian Naira|Nigeria", "KES|KSh |Kenyan Shilling|Kenya", "GHS|GH₵|Ghanaian Cedi|Ghana",
    "MAD|MAD |Moroccan Dirham|Morocco", "TND|TND |Tunisian Dinar|Tunisia", "ETB|Br |Ethiopian Birr|Ethiopia",
    "TZS|TSh |Tanzanian Shilling|Tanzania", "UGX|USh |Ugandan Shilling|Uganda",
    "BRL|R\$|Brazilian Real|Brazil", "MXN|Mex\$|Mexican Peso|Mexico", "ARS|AR\$|Argentine Peso|Argentina",
    "CLP|CL\$|Chilean Peso|Chile", "COP|COL\$|Colombian Peso|Colombia", "PEN|S/ |Peruvian Sol|Peru",
    "UYU|\$U|Uruguayan Peso|Uruguay", "BOB|Bs |Bolivian Boliviano|Bolivia", "DOP|RD\$|Dominican Peso|Dominican Republic",
    "JMD|J\$|Jamaican Dollar|Jamaica", "TTD|TT\$|Trinidad Dollar|Trinidad and Tobago",
    "KRW|₩|South Korean Won|South Korea", "THB|฿|Thai Baht|Thailand", "VND|₫|Vietnamese Dong|Vietnam",
    "IDR|Rp |Indonesian Rupiah|Indonesia", "MYR|RM |Malaysian Ringgit|Malaysia", "PHP|₱|Philippine Peso|Philippines",
    "PKR|Rs |Pakistani Rupee|Pakistan", "BDT|৳|Bangladeshi Taka|Bangladesh", "LKR|Rs |Sri Lankan Rupee|Sri Lanka",
    "NPR|Rs |Nepalese Rupee|Nepal", "AFN|؋|Afghan Afghani|Afghanistan", "MMK|K |Myanmar Kyat|Myanmar",
    "KHR|៛|Cambodian Riel|Cambodia", "LAK|₭|Lao Kip|Laos", "MNT|₮|Mongolian Tugrik|Mongolia",
    "KZT|₸|Kazakhstani Tenge|Kazakhstan", "UZS|soʻm |Uzbekistani Som|Uzbekistan", "GEL|₾|Georgian Lari|Georgia",
    "AMD|֏|Armenian Dram|Armenia", "AZN|₼|Azerbaijani Manat|Azerbaijan", "IRR|﷼|Iranian Rial|Iran",
    "IQD|IQD |Iraqi Dinar|Iraq", "JOD|JOD |Jordanian Dinar|Jordan", "LBP|L£|Lebanese Pound|Lebanon",
    "TWD|NT\$|New Taiwan Dollar|Taiwan", "MVR|Rf |Maldivian Rufiyaa|Maldives", "BTN|Nu |Bhutanese Ngultrum|Bhutan",
    "RSD|RSD |Serbian Dinar|Serbia", "ALL|L |Albanian Lek|Albania", "MKD|ден |Macedonian Denar|North Macedonia",
    "BAM|KM |Bosnia Convertible Mark|Bosnia and Herzegovina", "MDL|L |Moldovan Leu|Moldova",
    "BYN|Br |Belarusian Ruble|Belarus", "FJD|FJ\$|Fijian Dollar|Fiji", "PGK|K |Papua New Guinean Kina|Papua New Guinea",
    "XOF|CFA |West African CFA Franc|West Africa", "XAF|FCFA |Central African CFA Franc|Central Africa",
    "DZD|DA |Algerian Dinar|Algeria", "LYD|LD |Libyan Dinar|Libya", "SDG|SDG |Sudanese Pound|Sudan",
    "ZMW|ZK |Zambian Kwacha|Zambia", "BWP|P |Botswana Pula|Botswana", "MUR|Rs |Mauritian Rupee|Mauritius",
    "RWF|FRw |Rwandan Franc|Rwanda", "AOA|Kz |Angolan Kwanza|Angola", "MZN|MT |Mozambican Metical|Mozambique",
    "CRC|₡|Costa Rican Colon|Costa Rica", "GTQ|Q |Guatemalan Quetzal|Guatemala", "HNL|L |Honduran Lempira|Honduras",
    "PAB|B/. |Panamanian Balboa|Panama", "BSD|B\$|Bahamian Dollar|Bahamas", "BBD|Bds\$|Barbadian Dollar|Barbados"
)

val currencies: List<Currency> = currencyRaw.map { line ->
    val p = line.split("|")
    Currency(p[0], p[1], p[2], p[3])
}

fun currencyOf(key: String): Currency =
    currencies.firstOrNull { it.code == key } ?: currencies.firstOrNull { it.symbol == key } ?: currencies[0]

private val noDecimal = setOf("JPY", "KRW", "VND", "IDR", "CLP", "UGX", "RWF", "XOF", "XAF", "HUF", "ISK", "IRR", "LAK", "KHR", "MMK", "UZS")

private fun groupDigits(n: Long, indian: Boolean): String {
    val s = n.toString()
    if (s.length <= 3) return s
    if (!indian) return s.reversed().chunked(3).joinToString(",").reversed()
    val last3 = s.takeLast(3)
    val rest = s.dropLast(3)
    return rest.reversed().chunked(2).joinToString(",").reversed() + "," + last3
}

fun formatMoney(v: Double, c: Currency): String {
    val dec = c.code !in noDecimal
    val units = (abs(v) * (if (dec) 100.0 else 1.0)).roundToLong()
    val whole = if (dec) units / 100 else units
    val frac = if (dec) (units % 100).toInt() else 0
    val fracText = if (dec) "." + (if (frac < 10) "0" + frac else frac.toString()) else ""
    val neg = v < 0 && units > 0
    return (if (neg) "-" else "") + c.symbol + groupDigits(whole, c.code == "INR") + fracText
}

// =====================================================
// Banks, cards and wallet apps (badge = short name on the brand colour)
// =====================================================
data class BankInfo(val key: String, val name: String, val short: String, val color: Long, val kind: String = "bank")

private val bankRaw = listOf(
    "cash|Cash|CASH|2E7D32|cash",
    "sbi|State Bank of India|SBI|2D6CDF|bank",
    "pnb|Punjab National Bank|PNB|A20A3A|bank",
    "bob|Bank of Baroda|BOB|F15A29|bank",
    "canara|Canara Bank|CAN|0072BC|bank",
    "union|Union Bank of India|UBI|0066B3|bank",
    "boi|Bank of India|BOI|1C4F9C|bank",
    "indian_bank|Indian Bank|IB|1B4F9B|bank",
    "central_bank_of_india|Central Bank of India|CBI|E4002B|bank",
    "indian_overseas_bank|Indian Overseas Bank|IOB|0B4F8A|bank",
    "uco_bank|UCO Bank|UCO|1E5AA8|bank",
    "bank_of_maharashtra|Bank of Maharashtra|BOM|F7941D|bank",
    "punjab_sind_bank|Punjab & Sind Bank|PSB|E31E24|bank",
    "hdfc|HDFC Bank|HDFC|004C8F|bank",
    "icici|ICICI Bank|ICICI|F37E20|bank",
    "axis|Axis Bank|AXIS|97144D|bank",
    "kotak|Kotak Mahindra Bank|KOTAK|ED1C24|bank",
    "indusind|IndusInd Bank|IND|8B1D2C|bank",
    "yes|Yes Bank|YES|0062AC|bank",
    "idfc|IDFC FIRST Bank|IDFC|9C1D26|bank",
    "federal_bank|Federal Bank|FED|1A4C93|bank",
    "south_indian_bank|South Indian Bank|SIB|E31837|bank",
    "rbl_bank|RBL Bank|RBL|21409A|bank",
    "bandhan_bank|Bandhan Bank|BDN|E2231A|bank",
    "idbi_bank|IDBI Bank|IDBI|00836C|bank",
    "city_union_bank|City Union Bank|CUB|7A1F5C|bank",
    "karnataka_bank|Karnataka Bank|KBL|1F4E9A|bank",
    "karur_vysya_bank|Karur Vysya Bank|KVB|0070BB|bank",
    "tamilnad_mercantile_bank|Tamilnad Mercantile Bank|TMB|0B6AAE|bank",
    "jammu_kashmir_bank|Jammu & Kashmir Bank|JKB|0F5FA8|bank",
    "dcb_bank|DCB Bank|DCB|1D4F91|bank",
    "csb_bank|CSB Bank|CSB|0E5A9E|bank",
    "dhanlaxmi_bank|Dhanlaxmi Bank|DLB|009444|bank",
    "nainital_bank|Nainital Bank|NTB|124E9B|bank",
    "au_small_finance_bank|AU Small Finance Bank|AU|F26522|bank",
    "equitas_small_finance_bank|Equitas Small Finance Bank|EQT|8A1538|bank",
    "ujjivan_small_finance_bank|Ujjivan Small Finance Bank|UJJ|F58220|bank",
    "jana_small_finance_bank|Jana Small Finance Bank|JANA|00A3AD|bank",
    "suryoday_small_finance_bank|Suryoday Small Finance Bank|SURY|EE2E24|bank",
    "esaf_small_finance_bank|ESAF Small Finance Bank|ESAF|00A859|bank",
    "utkarsh_small_finance_bank|Utkarsh Small Finance Bank|UTK|E31E3C|bank",
    "capital_small_finance_bank|Capital Small Finance Bank|CSFB|0072BC|bank",
    "north_east_small_finance_bank|North East Small Finance Bank|NESFB|1F5FA6|bank",
    "shivalik_small_finance_bank|Shivalik Small Finance Bank|SHIV|1A5E9C|bank",
    "unity_small_finance_bank|Unity Small Finance Bank|UNITY|D32F2F|bank",
    "airtel_payments_bank|Airtel Payments Bank|AIRTEL|ED1C24|bank",
    "ippb|India Post Payments Bank|IPPB|E5322D|bank",
    "paytm|Paytm Payments Bank|PAYTM|00B9F1|bank",
    "fino_payments_bank|Fino Payments Bank|FINO|E65100|bank",
    "jio_payments_bank|Jio Payments Bank|JIO|0F3CC9|bank",
    "nsdl_payments_bank|NSDL Payments Bank|NSDL|0B5FA5|bank",
    "saraswat_bank|Saraswat Bank|SRB|0B6E4F|bank",
    "cosmos_bank|Cosmos Bank|COSMOS|8A1C7C|bank",
    "svc_co_operative_bank|SVC Co-operative Bank|SVC|1F4E9A|bank",
    "tjsb_bank|TJSB Bank|TJSB|1D4E89|bank",
    "nkgsb_co_op_bank|NKGSB Co-op Bank|NKGSB|0B5FA5|bank",
    "bharat_co_operative_bank|Bharat Co-operative Bank|BCB|B31B1B|bank",
    "kalupur_commercial_co_op_bank|Kalupur Commercial Co-op Bank|KCCB|0E5A9E|bank",
    "abhyudaya_co_op_bank|Abhyudaya Co-op Bank|ABHY|1B4F9B|bank",
    "american_express|American Express|AMEX|2E77BC|bank",
    "diners_club|Diners Club|DINERS|0079BE|bank",
    "sbi_card|SBI Card|SBIC|2D6CDF|bank",
    "bajaj_finserv|Bajaj Finserv|BAJAJ|0066B3|bank",
    "onecard|OneCard|1CARD|1A1A1A|bank",
    "slice|Slice|SLICE|6F5BFF|bank",
    "jupiter|Jupiter|JUP|F5A623|bank",
    "fi_money|Fi Money|FI|00B386|bank",
    "niyo|Niyo|NIYO|6B2FBA|bank",
    "navi|Navi|NAVI|2D67F6|bank",
    "hsbc|HSBC|HSBC|DB0011|bank",
    "sc|Standard Chartered|SC|0473EA|bank",
    "citi|Citi|CITI|056DAE|bank",
    "db|Deutsche Bank|DB|0018A8|bank",
    "dbs|DBS Bank|DBS|EF3340|bank",
    "barclays|Barclays|BARC|00AEEF|bank",
    "bnp|BNP Paribas|BNP|00915A|bank",
    "bofa|Bank of America|BofA|E31837|bank",
    "chase|Chase|CHASE|117ACA|bank",
    "enbd|Emirates NBD|ENBD|E8742B|bank",
    "doha_bank|Doha Bank|DOHA|7B1F3A|bank",
    "mashreq_bank|Mashreq Bank|MSQ|F26B21|bank",
    "first_abu_dhabi_bank|First Abu Dhabi Bank|FAB|0A2D6E|bank",
    "abu_dhabi_commercial_bank|Abu Dhabi Commercial Bank|ADCB|D1232A|bank",
    "sbm_bank_india|SBM Bank India|SBM|E31E24|bank",
    "credit_agricole|Credit Agricole|CA|00873C|bank",
    "societe_generale|Societe Generale|SG|E60028|bank",
    "mufg_bank|MUFG Bank|MUFG|E60012|bank",
    "mizuho_bank|Mizuho Bank|MIZ|0A3C8C|bank",
    "sumitomo_mitsui_bank|Sumitomo Mitsui Bank|SMBC|00A63D|bank",
    "woori_bank|Woori Bank|WOORI|0067AC|bank",
    "shinhan_bank|Shinhan Bank|SHIN|0046FF|bank",
    "keb_hana_bank|KEB Hana Bank|HANA|008C7A|bank",
    "bank_of_china|Bank of China|BOC|B5121B|bank",
    "icbc|ICBC|ICBC|C4161C|bank",
    "china_construction_bank|China Construction Bank|CCB|0057A8|bank",
    "qatar_national_bank|Qatar National Bank|QNB|6E1F3A|bank",
    "saudi_national_bank|Saudi National Bank|SNB|006C35|bank",
    "al_rajhi_bank|Al Rajhi Bank|RAJHI|1E5BA8|bank",
    "national_bank_of_kuwait|National Bank of Kuwait|NBK|0A4A8A|bank",
    "bank_muscat|Bank Muscat|MUSC|D32F2F|bank",
    "wells|Wells Fargo|WF|D71E28|bank",
    "capone|Capital One|CAP1|D03027|bank",
    "us_bank|US Bank|USB|0C2074|bank",
    "pnc_bank|PNC Bank|PNC|F58025|bank",
    "truist|Truist|TRU|5A2A82|bank",
    "goldman_sachs|Goldman Sachs|GS|6EA4D6|bank",
    "ally_bank|Ally Bank|ALLY|5E2A84|bank",
    "discover|Discover|DISC|F58220|bank",
    "charles_schwab|Charles Schwab|SCHW|00A0DF|bank",
    "citizens_bank|Citizens Bank|CIT|00A859|bank",
    "rbc|Royal Bank of Canada|RBC|005DAA|bank",
    "td|TD Bank|TD|34B233|bank",
    "bmo|BMO|BMO|0079C1|bank",
    "scotiabank|Scotiabank|SCOT|EC111A|bank",
    "cibc|CIBC|CIBC|B5121B|bank",
    "lloyds|Lloyds Bank|LLOY|006A4D|bank",
    "natwest|NatWest|NW|5A287D|bank",
    "santander|Santander|SAN|EC0000|bank",
    "nationwide|Nationwide|NATW|D2232A|bank",
    "halifax|Halifax|HFX|0072CE|bank",
    "monzo|Monzo|MONZO|FF4F40|bank",
    "starling_bank|Starling Bank|STAR|6935D3|bank",
    "revolut|Revolut|REV|2B2F3A|bank",
    "wise|Wise|WISE|9FE870|bank",
    "n26|N26|N26|36A18B|bank",
    "ing|ING|ING|FF6200|bank",
    "abn_amro|ABN AMRO|ABN|00A88F|bank",
    "rabobank|Rabobank|RABO|1B3A8C|bank",
    "commerzbank|Commerzbank|CBK|FFCC00|bank",
    "ubs|UBS|UBS|E60000|bank",
    "credit_suisse|Credit Suisse|CS|0A2A5A|bank",
    "intesa_sanpaolo|Intesa Sanpaolo|ISP|00A859|bank",
    "unicredit|UniCredit|UCR|E60028|bank",
    "bbva|BBVA|BBVA|004481|bank",
    "caixabank|CaixaBank|CAIX|0A8BCB|bank",
    "nordea|Nordea|NORD|00005E|bank",
    "danske_bank|Danske Bank|DANS|003755|bank",
    "anz|ANZ|ANZ|007DBA|bank",
    "cba|Commonwealth Bank|CBA|FFCC00|bank",
    "westpac|Westpac|WBC|D5002B|bank",
    "nab|NAB|NAB|E4002B|bank",
    "ocbc|OCBC|OCBC|E31E24|bank",
    "uob|UOB|UOB|0B3A82|bank",
    "maybank|Maybank|MBB|FFC20E|bank",
    "cimb|CIMB|CIMB|B5121B|bank",
    "bangkok_bank|Bangkok Bank|BBL|1E3A8A|bank",
    "kasikornbank|Kasikornbank|KBANK|138F2D|bank",
    "bank_mandiri|Bank Mandiri|MDR|003D79|bank",
    "bca|BCA|BCA|0060AF|bank",
    "standard_bank|Standard Bank|SBK|0033A1|bank",
    "firstrand|FirstRand|FRB|00A9CE|bank",
    "absa|Absa|ABSA|AF144B|bank",
    "nedbank|Nedbank|NED|00693E|bank",
    "access_bank|Access Bank|ACC|F26522|bank",
    "gtbank|GTBank|GTB|E04403|bank",
    "zenith_bank|Zenith Bank|ZEN|E31E24|bank",
    "equity_bank|Equity Bank|EQTY|A02B3F|bank",
    "kcb|KCB|KCB|0B8A3C|bank",
    "itau|Itau|ITAU|EC7000|bank",
    "bradesco|Bradesco|BRAD|CC092F|bank",
    "banco_do_brasil|Banco do Brasil|BB|FFD400|bank",
    "nubank|Nubank|NU|8A05BE|bank",
    "banorte|Banorte|BNTE|E31E24|bank",
    "bancolombia|Bancolombia|BCOL|FDDA24|bank",
    "phonepe|PhonePe|PE|5F259F|wallet",
    "gpay|Google Pay|GPAY|4285F4|wallet",
    "paytm_wallet_app|Paytm|PAYTM|00B9F1|wallet",
    "w_amazon_pay|Amazon Pay|AMZN|FF9900|wallet",
    "w_bhim_upi|BHIM UPI|BHIM|F26522|wallet",
    "w_mobikwik|MobiKwik|MOBI|2A9DF4|wallet",
    "w_freecharge|Freecharge|FC|F37021|wallet",
    "w_cred|CRED|CRED|1A1A1A|wallet",
    "w_whatsapp_pay|WhatsApp Pay|WA|25D366|wallet",
    "w_airtel_money|Airtel Money|AIRT|ED1C24|wallet",
    "w_jio_money|Jio Money|JIO|0F3CC9|wallet",
    "w_payzapp|PayZapp|PZ|E31837|wallet",
    "w_imobile_pay|iMobile Pay|IMOB|F37E20|wallet",
    "w_yono_sbi|YONO SBI|YONO|2D6CDF|wallet",
    "w_samsung_pay|Samsung Pay|SAMS|1428A0|wallet",
    "w_apple_pay|Apple Pay|APAY|1A1A1A|wallet",
    "w_paypal|PayPal|PP|003087|wallet",
    "w_venmo|Venmo|VNMO|3D95CE|wallet",
    "w_cash_app|Cash App|CASH\$|00D632|wallet",
    "w_google_wallet|Google Wallet|GW|4285F4|wallet",
    "w_alipay|Alipay|ALI|1677FF|wallet",
    "w_wechat_pay|WeChat Pay|WECH|07C160|wallet",
    "w_grabpay|GrabPay|GRAB|00B14F|wallet",
    "w_paytm_wallet|Paytm Wallet|PTMW|00B9F1|wallet"
)

val banks: List<BankInfo> = bankRaw.map { line ->
    val p = line.split("|")
    BankInfo(p[0], p[1], p[2], ("FF" + p[3]).toLong(16), p[4])
}

fun inferKind(bank: String): String =
    if (bank == "cash") "cash" else if (banks.any { it.key == bank && it.kind == "wallet" }) "upi" else "debit"

fun findBank(name: String): BankInfo? {
    val q = name.trim().lowercase()
    if (q.length < 2) return null
    return banks.firstOrNull { it.name.lowercase() == q || it.short.lowercase() == q }
        ?: banks.firstOrNull { it.name.lowercase().startsWith(q) }
        ?: banks.firstOrNull { it.short.length >= 3 && q.contains(it.short.lowercase()) }
}

/** Suggestions for the typed name: banks for cards, wallet apps for UPI, nothing for cash. */
fun suggestBanks(name: String, kind: String): List<BankInfo> {
    if (kind == "cash") return emptyList()
    val want = if (kind == "upi") "wallet" else "bank"
    val pool = banks.filter { it.kind == want }
    val q = name.trim().lowercase()
    if (q.isEmpty()) return pool.take(14)
    return pool.filter { it.name.lowercase().contains(q) || it.short.lowercase().contains(q) }.take(12)
}

// =====================================================
// Data model
// =====================================================
/** The one colour palette used for cards, categories and goals (12 colours). */
val accentChoices: List<Long> = listOf(
    0xFF9B40DE, // Purple
    0xFF4F8CFF, // Blue
    0xFF2EC4B6, // Teal
    0xFF34D399, // Green
    0xFF9CCC3C, // Lime
    0xFFFFD25E, // Yellow
    0xFFFF9A3D, // Orange
    0xFFFF6B7A, // Coral
    0xFFE5484D, // Red
    0xFFF472B6, // Pink
    0xFFD946EF, // Magenta
    0xFF64748B  // Slate
)
private val legacyColors: List<Long> = listOf(0xFF9B40DE, 0xFFFFD35C, 0xFF3DDC97, 0xFFFF6B7A, 0xFF4F8CFF)


data class Account(val id: Long, val name: String, val bank: String, val last4: String, val opening: Double, val color: Long, val kind: String = "debit", val expiry: String = "", val network: String = "", val holder: String = "")
data class Category(val name: String, val icon: String, val budget: Double, val type: String = "expense", val color: Long = 0L, val parent: String = "")
data class Tx(
    val id: Long,
    val type: String,
    val amount: Double,
    val accountId: Long,
    val category: String,
    val note: String,
    val date: Long,
    val attachment: String,
    val toAccountId: Long = 0L
)
data class UserPrefs(val name: String, val avatar: String, val currency: String, val dark: Boolean, val hideBalance: Boolean)
data class Goal(val id: Long, val name: String, val icon: String, val target: Double, val saved: Double, val deadline: Long, val color: Long)
data class Friend(val id: Long, val name: String)
data class Share(val person: Long, val amount: Double)
data class SplitEntry(
    val id: Long,
    val title: String,
    val amount: Double,
    val paidBy: Long,
    val shares: List<Share>,
    val date: Long,
    val settle: Boolean
)
data class Bill(
    val id: Long,
    val name: String,
    val amount: Double,
    val due: Long,
    val monthly: Boolean,
    val icon: String,
    val accountId: Long
)
data class AppData(
    val accounts: List<Account>,
    val categories: List<Category>,
    val txs: List<Tx>,
    val goals: List<Goal>,
    val friends: List<Friend>,
    val splits: List<SplitEntry>,
    val prefs: UserPrefs,
    val bills: List<Bill> = emptyList(),
    val debtPeople: List<DebtPerson> = emptyList(),
    val debts: List<Debt> = emptyList()
)

// =====================================================
// Debts: money you borrowed or lent. Kept apart from income and expenses.
// =====================================================
data class DebtPerson(val id: Long, val name: String, val phone: String = "", val notes: String = "")

data class Repayment(val id: Long, val amount: Double, val date: Long, val accountId: Long = 0L, val note: String = "")

data class Debt(
    val id: Long,
    val type: String,            // "borrowed" (you owe) or "lent" (owed to you)
    val personId: Long,
    val principal: Double,
    val interest: Double = 0.0,  // interest amount typed in by the person; never added automatically
    val rate: Double = 0.0,      // interest rate for reference only
    val frequency: String = "",
    val date: Long,
    val due: Long = 0L,
    val purpose: String = "",
    val accountId: Long = 0L,    // the account used, kept as a record
    val notes: String = "",
    val cancelled: Boolean = false,
    val repayments: List<Repayment> = emptyList(),
    val created: Long = 0L
)

fun debtTotal(x: Debt): Double = x.principal + x.interest
fun debtPaid(x: Debt): Double = x.repayments.sumOf { it.amount }
fun debtLeft(x: Debt): Double = maxOf(debtTotal(x) - debtPaid(x), 0.0)

/** Active, Partially Paid, Fully Paid, Overdue or Cancelled. A passed due date never marks a debt as paid. */
fun debtStatus(x: Debt, now: Long): String = when {
    x.cancelled -> "Cancelled"
    debtLeft(x) <= 0.005 -> "Fully Paid"
    x.due > 0 && dayStart(x.due) < dayStart(now) -> "Overdue"
    debtPaid(x) > 0.005 -> "Partially Paid"
    else -> "Active"
}

/** What you still have to pay (borrowed) or collect (lent), not counting cancelled debts. */
fun debtOutstanding(d: AppData, type: String): Double =
    d.debts.filter { !it.cancelled && it.type == type }.sumOf { debtLeft(it) }

fun debtPersonName(d: AppData, id: Long): String = d.debtPeople.firstOrNull { it.id == id }?.name ?: "Removed person"

val defaultIncomeCategories = listOf(
    Category("Salary", "briefcase", 0.0, "income"), Category("Freelance", "laptop", 0.0, "income"),
    Category("Business", "shopping_bag", 0.0, "income"), Category("Interest", "trending_up", 0.0, "income"),
    Category("Cashback", "credit_card", 0.0, "income"), Category("Gifts", "gift", 0.0, "income"),
    Category("Other Income", "wallet", 0.0, "income")
)

val defaultCategories = listOf(
    Category("Food", "utensils", 0.0), Category("Travel", "plane", 0.0), Category("Bills", "lightbulb", 0.0),
    Category("Shopping", "shopping_bag", 0.0), Category("Health", "heart_pulse", 0.0), Category("Rent", "house", 0.0),
    Category("Split", "users", 0.0), Category("Other", "package", 0.0)
) + defaultIncomeCategories

fun defaultData() = AppData(
    accounts = listOf(Account(1L, "Cash", "cash", "", 0.0, 0xFF9B40DE, "cash")),
    categories = defaultCategories.toMutableList().also { addSeedSubCategories(it) },
    txs = emptyList(),
    goals = emptyList(),
    friends = emptyList(),
    splits = emptyList(),
    prefs = UserPrefs("Friend", "av01", "INR", true, false)
)

/** A major category with the small ones that sit under it. */
private class SeedMajor(val type: String, val name: String, val icon: String, val subs: List<Pair<String, String>>)

private val seedMajors = listOf(
    SeedMajor("expense", "Food", "utensils", listOf("Milk" to "coffee", "Tea & Coffee" to "coffee", "Snacks" to "package", "Eating Out" to "utensils", "Fruits & Veggies" to "shopping_cart", "Sweets" to "gift")),
    SeedMajor("expense", "Transport", "car", listOf("Fuel & CNG" to "car", "Auto & Cab" to "car", "Metro & Bus" to "car", "Parking & Toll" to "receipt", "Vehicle Service" to "wrench")),
    SeedMajor("expense", "Travel", "plane", listOf("Trip" to "plane", "Camping" to "sun", "Hotel Stay" to "house", "Flights" to "plane", "Train Tickets" to "receipt")),
    SeedMajor("expense", "Bills", "lightbulb", listOf("Electricity" to "lightbulb", "Water" to "activity", "Internet & WiFi" to "smartphone", "Mobile Recharge" to "smartphone", "Gas Cylinder" to "package", "Subscriptions" to "film")),
    SeedMajor("expense", "Shopping", "shopping_bag", listOf("Groceries" to "shopping_cart", "Clothes" to "shirt", "Electronics" to "laptop", "Gift Items" to "gift")),
    SeedMajor("expense", "Health", "heart_pulse", listOf("Medicine" to "heart_pulse", "Doctor" to "activity", "Gym" to "activity")),
    SeedMajor("income", "Salary", "briefcase", listOf("Bonus" to "star", "Incentive" to "star")),
    SeedMajor("income", "Business", "shopping_bag", listOf("Shop Sales" to "shopping_bag", "Services" to "briefcase")),
    SeedMajor("income", "Interest", "trending_up", listOf("FD Interest" to "landmark", "Savings Interest" to "wallet"))
)

/** Adds the starter major and small categories that are not there yet. */
fun addSeedSubCategories(cats: MutableList<Category>) {
    for (m in seedMajors) {
        if (cats.none { it.type == m.type && it.name == m.name }) cats.add(Category(m.name, m.icon, 0.0, m.type))
        for (s in m.subs) {
            if (cats.none { it.name == s.first }) cats.add(Category(s.first, s.second, 0.0, m.type, 0L, m.name))
        }
    }
}

/** The category and all the small categories under it. */
fun familyNames(d: AppData, c: Category): Set<String> =
    setOf(c.name) + d.categories.filter { it.type == c.type && it.parent == c.name }.map { it.name }

/** The major category a name belongs to (itself when it is already a major one). */
fun majorName(d: AppData, name: String, type: String): String {
    val c = d.categories.firstOrNull { it.name == name && it.type == type } ?: return name
    return if (c.parent.isNotEmpty() && d.categories.any { it.name == c.parent && it.type == type }) c.parent else name
}

private fun JSONArray.objs(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

fun parseData(o: JSONObject): AppData {
    val accounts = o.getJSONArray("accounts").objs().map { x ->
        val rawColor = if (x.has("colorHex")) x.getLong("colorHex") else legacyColors[x.optInt("color", 0) % legacyColors.size]
        val color = if (rawColor == 0xFF8E60FF) 0xFF9B40DE else rawColor
        val bankKey = x.optString("bank", "")
        Account(x.getLong("id"), x.getString("name"), bankKey, x.optString("last4", ""), x.getDouble("opening"), color, x.optString("kind", "").ifEmpty { inferKind(bankKey) }, x.optString("exp", ""), x.optString("net", ""), x.optString("holder", ""))
    }.toMutableList()
    val cats = o.getJSONArray("categories").objs().map { x ->
        Category(x.getString("name"), normCategoryIcon(x.getString("emoji"), x.getString("name")), x.optDouble("budget", 0.0), x.optString("type", "expense"), x.optLong("color", 0L), x.optString("parent", ""))
    }.toMutableList()
    val txs = o.getJSONArray("txs").objs().map { x ->
        Tx(
            x.getLong("id"), x.getString("type"), x.getDouble("amount"),
            if (x.has("account")) x.getLong("account") else 1L,
            x.getString("category"), x.optString("note", ""), x.getLong("date"), x.optString("att", ""), x.optLong("to", 0L)
        )
    }
    val goals = (o.optJSONArray("goals") ?: JSONArray()).objs().map { x ->
        Goal(x.getLong("id"), x.getString("name"), normGoalIcon(x.getString("emoji")), x.getDouble("target"), x.getDouble("saved"), x.optLong("deadline", 0L), x.optLong("color", 0xFF8E60FF))
    }
    val friends = (o.optJSONArray("friends") ?: JSONArray()).objs().map { x -> Friend(x.getLong("id"), x.getString("name")) }
    val splits = (o.optJSONArray("splits") ?: JSONArray()).objs().map { x ->
        SplitEntry(
            x.getLong("id"), x.getString("title"), x.getDouble("amount"), x.getLong("paidBy"),
            x.getJSONArray("shares").objs().map { s -> Share(s.getLong("p"), s.getDouble("a")) },
            x.getLong("date"), x.optBoolean("settle", false)
        )
    }
    val bills = (o.optJSONArray("bills") ?: JSONArray()).objs().map { x ->
        Bill(
            x.getLong("id"), x.getString("name"), x.getDouble("amount"), x.getLong("due"),
            x.optBoolean("monthly", true), normCategoryIcon(x.optString("icon", "receipt"), "Bills"), x.optLong("account", 0L)
        )
    }
    val debtPeople = (o.optJSONArray("debtPeople") ?: JSONArray()).objs().map { x ->
        DebtPerson(x.getLong("id"), x.getString("name"), x.optString("phone", ""), x.optString("notes", ""))
    }
    val debts = (o.optJSONArray("debts") ?: JSONArray()).objs().map { x ->
        Debt(
            x.getLong("id"), x.getString("type"), x.getLong("person"), x.getDouble("principal"),
            x.optDouble("interest", 0.0), x.optDouble("rate", 0.0), x.optString("freq", ""),
            x.getLong("date"), x.optLong("due", 0L), x.optString("purpose", ""), x.optLong("acc", 0L),
            x.optString("notes", ""), x.optBoolean("cancelled", false),
            (x.optJSONArray("reps") ?: JSONArray()).objs().map { r ->
                Repayment(r.getLong("id"), r.getDouble("amount"), r.getLong("date"), r.optLong("acc", 0L), r.optString("note", ""))
            },
            x.optLong("created", 0L)
        )
    }
    val p = o.getJSONObject("prefs")
    if (accounts.isEmpty()) accounts.add(Account(1L, "Cash", "cash", "", 0.0, 0xFF9B40DE, "cash"))
    if (cats.isEmpty()) cats.addAll(defaultCategories)
    if (cats.none { it.type == "income" }) cats.addAll(defaultIncomeCategories)
    if (cats.none { it.name == "Split" }) cats.add(Category("Split", "users", 0.0))
    if (o.optInt("subcats", 0) < 1) addSeedSubCategories(cats)
    return AppData(
        accounts, cats, txs, goals, friends, splits,
        UserPrefs(
            p.getString("name"), normAvatar(p.optString("avatar", "user")), currencyOf(p.getString("currency")).code,
            p.getBoolean("dark"), p.optBoolean("hide", false)
        ),
        bills,
        debtPeople,
        debts
    )
}

fun toJson(d: AppData): JSONObject {
    val o = JSONObject()
    val a = JSONArray()
    for (x in d.accounts) {
        a.put(JSONObject().put("id", x.id).put("name", x.name).put("bank", x.bank).put("last4", x.last4).put("opening", x.opening).put("colorHex", x.color).put("kind", x.kind).put("exp", x.expiry).put("net", x.network).put("holder", x.holder))
    }
    val c = JSONArray()
    for (x in d.categories) c.put(JSONObject().put("name", x.name).put("emoji", x.icon).put("budget", x.budget).put("type", x.type).put("color", x.color).put("parent", x.parent))
    val t = JSONArray()
    for (x in d.txs) {
        t.put(
            JSONObject().put("id", x.id).put("type", x.type).put("amount", x.amount).put("account", x.accountId)
                .put("category", x.category).put("note", x.note).put("date", x.date).put("att", x.attachment).put("to", x.toAccountId)
        )
    }
    val g = JSONArray()
    for (x in d.goals) {
        g.put(JSONObject().put("id", x.id).put("name", x.name).put("emoji", x.icon).put("target", x.target).put("saved", x.saved).put("deadline", x.deadline).put("color", x.color))
    }
    val f = JSONArray()
    for (x in d.friends) f.put(JSONObject().put("id", x.id).put("name", x.name))
    val s = JSONArray()
    for (x in d.splits) {
        val sh = JSONArray()
        for (y in x.shares) sh.put(JSONObject().put("p", y.person).put("a", y.amount))
        s.put(JSONObject().put("id", x.id).put("title", x.title).put("amount", x.amount).put("paidBy", x.paidBy).put("date", x.date).put("settle", x.settle).put("shares", sh))
    }
    val bl = JSONArray()
    for (x in d.bills) {
        bl.put(JSONObject().put("id", x.id).put("name", x.name).put("amount", x.amount).put("due", x.due).put("monthly", x.monthly).put("icon", x.icon).put("account", x.accountId))
    }
    o.put("bills", bl)
    o.put("accounts", a)
    o.put("categories", c)
    o.put("txs", t)
    o.put("goals", g)
    o.put("friends", f)
    o.put("splits", s)
    o.put("subcats", 1)
    val dpA = JSONArray()
    for (x in d.debtPeople) dpA.put(JSONObject().put("id", x.id).put("name", x.name).put("phone", x.phone).put("notes", x.notes))
    val dbA = JSONArray()
    for (x in d.debts) {
        val rp = JSONArray()
        for (r in x.repayments) rp.put(JSONObject().put("id", r.id).put("amount", r.amount).put("date", r.date).put("acc", r.accountId).put("note", r.note))
        dbA.put(
            JSONObject().put("id", x.id).put("type", x.type).put("person", x.personId).put("principal", x.principal)
                .put("interest", x.interest).put("rate", x.rate).put("freq", x.frequency).put("date", x.date).put("due", x.due)
                .put("purpose", x.purpose).put("acc", x.accountId).put("notes", x.notes).put("cancelled", x.cancelled)
                .put("created", x.created).put("reps", rp)
        )
    }
    o.put("debtPeople", dpA)
    o.put("debts", dbA)
    o.put("prefs", JSONObject().put("name", d.prefs.name).put("avatar", d.prefs.avatar).put("currency", d.prefs.currency).put("dark", d.prefs.dark).put("hide", d.prefs.hideBalance))
    return o
}

fun loadData(ctx: Context): AppData {
    val raw = ctx.getSharedPreferences("drwallet", Context.MODE_PRIVATE).getString("data_v2", null) ?: return defaultData()
    return try {
        parseData(JSONObject(raw))
    } catch (e: Exception) {
        defaultData()
    }
}

fun saveData(ctx: Context, d: AppData) {
    ctx.getSharedPreferences("drwallet", Context.MODE_PRIVATE).edit().putString("data_v2", toJson(d).toString()).apply()
}

// =====================================================
// Calculations
// =====================================================
fun balanceOf(d: AppData, a: Account): Double {
    var b = a.opening
    for (t in d.txs) {
        if (t.type == "transfer") {
            if (t.accountId == a.id) b -= t.amount
            if (t.toAccountId == a.id) b += t.amount
        } else if (t.accountId == a.id) {
            if (t.type == "income") b += t.amount else b -= t.amount
        }
    }
    return b
}

/** Positive: friend owes me. Negative: I owe the friend. Me is id 0. */
fun balanceWith(d: AppData, friendId: Long): Double {
    var b = 0.0
    for (e in d.splits) {
        if (e.paidBy == 0L) {
            b += e.shares.filter { it.person == friendId }.sumOf { it.amount }
        } else if (e.paidBy == friendId) {
            b -= e.shares.filter { it.person == 0L }.sumOf { it.amount }
        }
    }
    return b
}

fun monthBounds(offset: Int): Pair<Long, Long> {
    val c = Calendar.getInstance()
    c.set(Calendar.DAY_OF_MONTH, 1)
    c.add(Calendar.MONTH, offset)
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    val start = c.timeInMillis
    c.add(Calendar.MONTH, 1)
    return Pair(start, c.timeInMillis)
}

fun dayStart(t: Long): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = t
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

fun sumTx(txs: List<Tx>, type: String, from: Long, to: Long): Double =
    txs.filter { it.type == type && it.date >= from && it.date < to }.sumOf { it.amount }

class Series(val labels: List<String>, val income: List<Double>, val expense: List<Double>)

/** period: 0 = week (daily), 1 = month (running total), 2 = year (monthly) */
fun buildSeries(txs: List<Tx>, period: Int): Series {
    val labels = mutableListOf<String>()
    val inc = mutableListOf<Double>()
    val exp = mutableListOf<Double>()
    val now = Calendar.getInstance()
    if (period == 0) {
        for (i in 6 downTo 0) {
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, -i)
            val s = dayStart(c.timeInMillis)
            labels.add(SimpleDateFormat("EEE", Locale.getDefault()).format(Date(s)))
            inc.add(sumTx(txs, "income", s, s + DAY_MS))
            exp.add(sumTx(txs, "expense", s, s + DAY_MS))
        }
    } else if (period == 1) {
        val first = monthBounds(0).first
        val days = now.get(Calendar.DAY_OF_MONTH)
        var ci = 0.0
        var ce = 0.0
        for (d in 1..days) {
            val s = first + (d - 1) * DAY_MS
            ci += sumTx(txs, "income", s, s + DAY_MS)
            ce += sumTx(txs, "expense", s, s + DAY_MS)
            labels.add(d.toString())
            inc.add(ci)
            exp.add(ce)
        }
    } else {
        val cm = now.get(Calendar.MONTH)
        for (m in 0..cm) {
            val c = Calendar.getInstance()
            c.set(Calendar.DAY_OF_MONTH, 1)
            c.set(Calendar.MONTH, m)
            c.set(Calendar.HOUR_OF_DAY, 0)
            c.set(Calendar.MINUTE, 0)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            val s = c.timeInMillis
            c.add(Calendar.MONTH, 1)
            val e = c.timeInMillis
            labels.add(SimpleDateFormat("MMM", Locale.getDefault()).format(Date(s)))
            inc.add(sumTx(txs, "income", s, e))
            exp.add(sumTx(txs, "expense", s, e))
        }
    }
    if (labels.size == 1) {
        labels.add(0, "")
        inc.add(0, 0.0)
        exp.add(0, 0.0)
    }
    return Series(labels, inc, exp)
}

fun numText(d: Double): String = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()

fun validAmount(v: String): Boolean = v.all { it.isDigit() || it == '.' } && v.count { it == '.' } <= 1

fun txIcon(d: AppData, t: Tx): Int {
    if (t.type == "transfer") return R.drawable.lucide_arrow_left_right
    val c = d.categories.firstOrNull { it.name == t.category && it.type == t.type }
    if (c != null) return iconFor(c.icon)
    return if (t.type == "income") R.drawable.lucide_banknote else R.drawable.lucide_package
}

fun mask(a: Account): String = if (a.last4.isBlank()) "" else "•••• " + a.last4

// =====================================================
// Receipt attachments (stored privately inside the app)
// =====================================================
fun saveAttachment(ctx: Context, uri: Uri): String? {
    return try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > 1600 || opts.outHeight / sample > 1600) sample *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }
        if (bmp == null) {
            null
        } else {
            val name = "att_" + System.currentTimeMillis() + ".jpg"
            FileOutputStream(File(ctx.filesDir, name)).use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 85, out) }
            name
        }
    } catch (e: Exception) {
        null
    }
}

fun loadBitmapFile(ctx: Context, name: String, max: Int): Bitmap? {
    return try {
        val path = File(ctx.filesDir, name).absolutePath
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        var s = 1
        while (o.outWidth / s > max || o.outHeight / s > max) s *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = s }
        BitmapFactory.decodeFile(path, o2)
    } catch (e: Exception) {
        null
    }
}

fun buildAlerts(d: AppData, cur: Currency): List<String> {
    val out = mutableListOf<String>()
    val b = monthBounds(0)
    for (c in d.categories.filter { it.type == "expense" }) {
        if (c.budget > 0) {
            val fam = familyNames(d, c)
            val spent = d.txs.filter { it.type == "expense" && it.category in fam && it.date >= b.first && it.date < b.second }.sumOf { it.amount }
            if (spent > c.budget) {
                out.add(c.name + " budget exceeded by " + formatMoney(spent - c.budget, cur))
            } else if (spent >= c.budget * 0.8) {
                out.add(c.name + " budget is " + (spent / c.budget * 100).toInt() + "% used")
            }
        }
    }
    val now = System.currentTimeMillis()
    for (g in d.goals) {
        if (g.target > 0 && g.saved >= g.target) {
            out.add("Goal reached: " + g.name)
        } else if (g.deadline > 0) {
            val days = ((g.deadline - now) / DAY_MS).toInt()
            if (days in 0..7) out.add(g.name + " ends in " + days + " day(s)")
        }
    }
    val today0 = dayStart(now)
    for (bl in d.bills) {
        val days = ((dayStart(bl.due) - today0) / DAY_MS).toInt()
        if (days < 0) {
            out.add(bl.name + " is overdue (" + formatMoney(bl.amount, cur) + ")")
        } else if (days <= 3) {
            out.add(bl.name + " is due " + (if (days == 0) "today" else "in " + days + " day(s)"))
        }
    }
    for (f in d.friends) {
        val bal = balanceWith(d, f.id)
        if (bal > 0.005) out.add(f.name + " owes you " + formatMoney(bal, cur))
        else if (bal < -0.005) out.add("You owe " + f.name + " " + formatMoney(-bal, cur))
    }
    return out
}

// =====================================================
// Bills
// =====================================================
fun addMonths(t: Long, n: Int): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = t
    c.add(Calendar.MONTH, n)
    return c.timeInMillis
}

/** Records the bill as an expense and moves a monthly bill to next month (one-time bills are removed). */
fun payBill(d: AppData, b: Bill): AppData {
    val now = System.currentTimeMillis()
    val accId = if (d.accounts.any { it.id == b.accountId }) b.accountId else d.accounts.first().id
    val tx = Tx(now, "expense", b.amount, accId, "Bills", b.name, now, "")
    val bills = if (b.monthly) d.bills.map { if (it.id == b.id) it.copy(due = addMonths(b.due, 1)) else it } else d.bills.filter { it.id != b.id }
    return d.copy(txs = d.txs + tx, bills = bills)
}

// =====================================================
// Balance trend (this month against the same days last month)
// =====================================================
fun balanceAt(d: AppData, upTo: Long): Double {
    var b = d.accounts.sumOf { it.opening }
    for (t in d.txs) {
        if (t.date < upTo) {
            if (t.type == "income") b += t.amount else if (t.type == "expense") b -= t.amount
        }
    }
    return b
}

class Trend(val thisMonth: List<Double>, val lastMonth: List<Double>, val diff: Double, val pct: Double?)

fun buildTrend(d: AppData): Trend {
    val cur = monthBounds(0)
    val prev = monthBounds(-1)
    val prevDays = ((prev.second - prev.first) / DAY_MS).toInt().coerceAtLeast(1)
    val elapsed = (((dayStart(System.currentTimeMillis()) - cur.first) / DAY_MS).toInt() + 1).coerceAtLeast(1)
    val n = maxOf(elapsed, 2)
    val a = mutableListOf<Double>()
    val b = mutableListOf<Double>()
    for (i in 0 until n) {
        val dayA = minOf(i, elapsed - 1)
        a.add(balanceAt(d, cur.first + (dayA + 1) * DAY_MS))
        val dayB = minOf(i, prevDays - 1)
        b.add(balanceAt(d, prev.first + (dayB + 1) * DAY_MS))
    }
    val nowBal = a.last()
    val base = b[minOf(elapsed, prevDays) - 1]
    val pct = if (abs(base) > 0.005) (nowBal - base) / abs(base) * 100.0 else null
    return Trend(a, b, nowBal - base, pct)
}

// =====================================================
// Financial health score (a simple in-app estimate, not a credit score)
// =====================================================
class HealthFactor(val name: String, val score: Int, val note: String, val available: Boolean = true)
class Health(val score: Int, val label: String, val factors: List<HealthFactor>, val hasData: Boolean = true)

/**
 * The score is the weighted average of only the parts that have real data behind them.
 * With no data at all there is no score.
 */
fun buildHealth(d: AppData): Health {
    val b = monthBounds(0)
    val monthTx = d.txs.filter { it.date >= b.first && it.date < b.second }
    val income = monthTx.filter { it.type == "income" }.sumOf { it.amount }
    val spent = monthTx.filter { it.type == "expense" }.sumOf { it.amount }

    // savings rate: needs income (or spending) this month
    val savingsOk = income > 0 || spent > 0
    var savings = 0
    val savingsNote: String
    if (income > 0) {
        val rate = (income - spent) / income
        savings = ((rate / 0.2) * 100).coerceIn(0.0, 100.0).roundToInt()
        savingsNote = "Saving " + (rate * 100).roundToInt() + "% of income this month"
    } else if (spent > 0) {
        savingsNote = "Spending with no income recorded"
    } else {
        savingsNote = "Add income to measure this"
    }

    // budgets: needs at least one budget and some spending
    val budgeted = d.categories.filter { it.budget > 0 }
    val within = budgeted.count { c ->
        monthTx.filter { it.type == "expense" && it.category in familyNames(d, c) }.sumOf { it.amount } <= c.budget
    }
    val budgetOk = budgeted.isNotEmpty() && spent > 0
    val budgetScore = if (budgetOk) within * 100 / budgeted.size else 0
    val budgetNote = if (budgeted.isEmpty()) "Set budgets to measure this" else if (spent <= 0) "Spend something to measure this" else within.toString() + " of " + budgeted.size + " budgets on track"

    // cash cushion: needs some spending in the last three months
    var spent3 = 0.0
    for (o in -2..0) {
        val bb = monthBounds(o)
        spent3 += sumTx(d.txs, "expense", bb.first, bb.second)
    }
    val avg = maxOf(spent3 / 3.0, spent)
    val total = d.accounts.sumOf { balanceOf(d, it) }
    val months = if (avg > 0) total / avg else 0.0
    val cushionOk = avg > 0
    val cushion = if (cushionOk) ((months / 3.0) * 100).coerceIn(0.0, 100.0).roundToInt() else 0
    val cushionNote = if (!cushionOk) "Add expenses to measure this" else "Covers about " + (Math.round(months * 10) / 10.0) + " months of spending"

    // bills: needs at least one bill
    val today0 = dayStart(System.currentTimeMillis())
    val overdue = d.bills.count { dayStart(it.due) < today0 }
    val billsOk = d.bills.isNotEmpty()
    val billsScore = if (billsOk) (100 - overdue * 40).coerceAtLeast(0) else 0
    val billsNote = if (!billsOk) "Add a bill to measure this" else if (overdue == 0) "No overdue bills" else overdue.toString() + " overdue bill(s)"

    val weights = listOf(0.35, 0.25, 0.25, 0.15)
    val scores = listOf(savings, budgetScore, cushion, billsScore)
    val oks = listOf(savingsOk, budgetOk, cushionOk, billsOk)
    var wsum = 0.0
    var ssum = 0.0
    for (i in 0..3) {
        if (oks[i]) {
            wsum += weights[i]
            ssum += scores[i] * weights[i]
        }
    }
    val has = wsum > 0
    val score = if (has) (ssum / wsum).roundToInt() else 0
    val label = if (!has) "No data yet" else if (score >= 80) "Excellent" else if (score >= 60) "Good" else if (score >= 40) "Fair" else "Needs attention"
    return Health(
        score, label,
        listOf(
            HealthFactor("Savings rate", savings, savingsNote, savingsOk),
            HealthFactor("Budget control", budgetScore, budgetNote, budgetOk),
            HealthFactor("Cash cushion", cushion, cushionNote, cushionOk),
            HealthFactor("Bills on time", billsScore, billsNote, billsOk)
        ),
        has
    )
}

// =====================================================
// Financial tips (rule based, from your own numbers)
// =====================================================
class Tip(val icon: Int, val title: String, val text: String)

fun buildTips(d: AppData, h: Health, cur: Currency): List<Tip> {
    val tips = mutableListOf<Tip>()
    val b = monthBounds(0)
    val exp = d.txs.filter { it.type == "expense" && it.date >= b.first && it.date < b.second }
    val income = d.txs.filter { it.type == "income" && it.date >= b.first && it.date < b.second }.sumOf { it.amount }
    val spent = exp.sumOf { it.amount }
    val top = exp.groupBy { it.category }.map { Pair(it.key, it.value.sumOf { t -> t.amount }) }.maxByOrNull { it.second }

    if (h.factors[0].available && h.factors[0].score < 50 && income > 0) {
        tips.add(Tip(R.drawable.lucide_banknote, "Pay yourself first", "Try to set aside about " + formatMoney(income * 0.2, cur) + " (20% of this month's income) as soon as it arrives."))
    }
    if (top != null && spent > 0 && top.second / spent > 0.4) {
        tips.add(Tip(R.drawable.lucide_chart_pie, top.first + " is your biggest cost", top.first + " is " + (top.second / spent * 100).roundToInt() + "% of this month's spending. A budget for it can help."))
    }
    if (d.categories.none { it.budget > 0 }) {
        tips.add(Tip(R.drawable.lucide_target, "Set a budget", "Pick one category and give it a monthly limit in Planning, then watch the bar."))
    }
    if (h.factors[2].available && h.factors[2].score < 50) {
        tips.add(Tip(R.drawable.lucide_shield, "Build a cushion", "Aim to keep about 3 months of spending in an easy-to-reach account."))
    }
    if (d.bills.any { dayStart(it.due) < dayStart(System.currentTimeMillis()) }) {
        tips.add(Tip(R.drawable.lucide_receipt, "Clear overdue bills", "Paying late can mean extra charges. Tap Pay on an overdue bill to settle it."))
    }
    if (d.goals.isEmpty()) {
        tips.add(Tip(R.drawable.lucide_target, "Save for something", "A goal with a deadline makes saving easier to stick to. Create one in Planning."))
    }
    val general = listOf(
        Tip(R.drawable.lucide_lightbulb, "Try the 50/30/20 rule", "Roughly 50% of income for needs, 30% for wants and 20% for savings."),
        Tip(R.drawable.lucide_wallet, "Record small spends too", "Tea, snacks and small payments add up. Logging them shows where money really goes."),
        Tip(R.drawable.lucide_activity, "Review once a week", "Five minutes with Insights each week catches problems early.")
    )
    val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    var i = 0
    while (tips.size < 3 && i < general.size) {
        tips.add(general[(day + i) % general.size])
        i++
    }
    return tips.take(3)
}

// =====================================================
// Calculator style amount entry
// =====================================================
/** Evaluates things like 450+120*2. Returns null if it is not a valid number yet. */
fun evalExpr(s: String): Double? {
    var e = s
    while (e.isNotEmpty() && e.last() in "+-*/") e = e.dropLast(1)
    if (e.isEmpty()) return null
    val nums = mutableListOf<Double>()
    val ops = mutableListOf<Char>()
    val cur = StringBuilder()
    for (ch in e) {
        if (ch in "+-*/" && !(ch == '-' && cur.isEmpty() && nums.isEmpty())) {
            nums.add(cur.toString().toDoubleOrNull() ?: return null)
            ops.add(ch)
            cur.setLength(0)
        } else {
            cur.append(ch)
        }
    }
    nums.add(cur.toString().toDoubleOrNull() ?: return null)
    val n2 = mutableListOf(nums[0])
    val o2 = mutableListOf<Char>()
    for (i in ops.indices) {
        val b = nums[i + 1]
        if (ops[i] == '*') {
            n2[n2.size - 1] = n2[n2.size - 1] * b
        } else if (ops[i] == '/') {
            if (b == 0.0) return null
            n2[n2.size - 1] = n2[n2.size - 1] / b
        } else {
            n2.add(b)
            o2.add(ops[i])
        }
    }
    var r = n2[0]
    for (i in o2.indices) r = if (o2[i] == '+') r + n2[i + 1] else r - n2[i + 1]
    return Math.round(r * 100) / 100.0
}

// =====================================================
// Bars for the daily trend graph
// =====================================================
class BarSeries(
    val labels: List<String>,
    val fullLabels: List<String>,
    val cur: List<Double>,
    val prev: List<Double>,
    val future: List<Boolean>
)

/** period: 0 = this week (days), 1 = this month (days), 2 = this year (months). prev = the same slot one period earlier. */
fun buildBars(txs: List<Tx>, period: Int, type: String = "expense"): BarSeries {
    val labels = mutableListOf<String>()
    val full = mutableListOf<String>()
    val cur = mutableListOf<Double>()
    val prev = mutableListOf<Double>()
    val future = mutableListOf<Boolean>()
    val now = System.currentTimeMillis()
    val today = dayStart(now)
    if (period == 0) {
        val c = Calendar.getInstance()
        c.firstDayOfWeek = Calendar.MONDAY
        c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        val ws = dayStart(c.timeInMillis)
        for (i in 0..6) {
            val s = ws + i * DAY_MS
            labels.add(SimpleDateFormat("EEE", Locale.getDefault()).format(Date(s)))
            full.add(SimpleDateFormat("EEEE, d MMM", Locale.getDefault()).format(Date(s)))
            future.add(s > today)
            cur.add(if (s > today) 0.0 else sumTx(txs, type, s, s + DAY_MS))
            prev.add(sumTx(txs, type, s - 7 * DAY_MS, s - 6 * DAY_MS))
        }
    } else if (period == 1) {
        val first = monthBounds(0).first
        val pb = monthBounds(-1)
        val days = ((monthBounds(0).second - first) / DAY_MS).toInt()
        val prevDays = ((pb.second - pb.first) / DAY_MS).toInt()
        for (i in 0 until days) {
            val s = first + i * DAY_MS
            labels.add((i + 1).toString())
            full.add(SimpleDateFormat("d MMMM", Locale.getDefault()).format(Date(s)))
            future.add(s > today)
            cur.add(if (s > today) 0.0 else sumTx(txs, type, s, s + DAY_MS))
            prev.add(if (i < prevDays) sumTx(txs, type, pb.first + i * DAY_MS, pb.first + (i + 1) * DAY_MS) else 0.0)
        }
    } else {
        for (m in 0..11) {
            val c = Calendar.getInstance()
            c.set(Calendar.DAY_OF_MONTH, 1)
            c.set(Calendar.MONTH, m)
            c.set(Calendar.HOUR_OF_DAY, 0)
            c.set(Calendar.MINUTE, 0)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            val s = c.timeInMillis
            val label = SimpleDateFormat("MMM", Locale.getDefault()).format(Date(s))
            labels.add(label.take(1))
            full.add(SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(s)))
            c.add(Calendar.MONTH, 1)
            val e = c.timeInMillis
            c.add(Calendar.MONTH, -1)
            c.add(Calendar.YEAR, -1)
            val ps = c.timeInMillis
            c.add(Calendar.MONTH, 1)
            val pe = c.timeInMillis
            future.add(s > now)
            cur.add(if (s > now) 0.0 else sumTx(txs, type, s, e))
            prev.add(sumTx(txs, type, ps, pe))
        }
    }
    return BarSeries(labels, full, cur, prev, future)
}

// =====================================================
// Short amounts for the calendar (5K, 1.2L, 3Cr ...)
// =====================================================
fun compactAmount(v: Double, indian: Boolean): String {
    val a = abs(v)
    val div: Double
    val suf: String
    if (indian && a >= 1e7) {
        div = 1e7
        suf = "Cr"
    } else if (indian && a >= 1e5) {
        div = 1e5
        suf = "L"
    } else if (!indian && a >= 1e6) {
        div = 1e6
        suf = "M"
    } else if (a >= 1e3) {
        div = 1e3
        suf = "K"
    } else {
        div = 1.0
        suf = ""
    }
    val x = a / div
    if (suf.isEmpty()) return Math.round(x).toString()
    val r = Math.round(x * 10) / 10.0
    return (if (r % 1.0 == 0.0) r.toLong().toString() else r.toString()) + suf
}

// =====================================================
// Type a transaction ("car fuel 100")
// =====================================================
class QuickEntry(val amount: Double, val note: String, val category: String, val income: Boolean)

private val quickCurrencyWords = setOf("rs", "rs.", "inr", "rupees", "rupee", "₹", "rupaye", "rupay", "rupaiye")

/** Finds the amount and the words around it. Returns null until there is an amount. */
fun parseQuick(text: String, d: AppData): QuickEntry? {
    val tokens = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return null
    var amount = 0.0
    var amountIdx = -1
    for (i in tokens.indices.reversed()) {
        var num = tokens[i].lowercase().replace("₹", "").replace(",", "").removeSuffix("/-").removePrefix("rs.").removePrefix("rs").removeSuffix("rs")
        var mult = 1.0
        if (num.endsWith("k")) {
            mult = 1000.0
            num = num.dropLast(1)
        }
        val v = num.toDoubleOrNull()
        if (v != null && v > 0) {
            amount = v * mult
            amountIdx = i
            break
        }
    }
    if (amountIdx < 0) return null
    val words = tokens.filterIndexed { i, w -> i != amountIdx && w.lowercase() !in quickCurrencyWords }
    val income = Words.isIncome(words.joinToString(" "))
    val cats = d.categories.filter { it.type == (if (income) "income" else "expense") }
    val catName: String? = suggestCategory(d, words.joinToString(" "), income)
    val fallback = if (income) {
        (cats.firstOrNull { it.name == "Other Income" } ?: cats.firstOrNull())?.name ?: "Income"
    } else {
        (cats.firstOrNull { it.name == "Other" } ?: cats.firstOrNull())?.name ?: "Other"
    }
    val cat = catName ?: fallback
    val note = words.joinToString(" ").ifBlank { cat }
    return QuickEntry(amount, note, cat, income)
}
