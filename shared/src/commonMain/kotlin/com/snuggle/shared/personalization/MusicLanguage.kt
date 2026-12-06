package com.snuggle.shared.personalization

enum class MusicLanguage(val displayName: String, val searchKeywords: List<String>) {
    TAMIL("Tamil", listOf("tamil", "kollywood", "anirudh", "a.r. rahman", "ar rahman", "ilayaraja", "ilaiyaraaja", "yuvan", "harris jayaraj", "santhosh narayanan", "dharan", "d. imman", "d imman", "gv prakash", "g.v. prakash", "pradeep kumar", "sean roldan", "vijay antony", "hiphop tamizha", "sai abhyankkar", "sidsriram", "sid sriram", "s.p. balasubrahmanyam", "spb", "dhanush", "chinmayi", "saindhavi", "harish raghavendra", "andrea jeremiah", "sony music south", "think music", "saregama tamil", "sun tv")),
    MALAYALAM("Malayalam", listOf("malayalam", "mollywood", "sushin shyam", "hesham", "heshem abdul wahab", "shaan rahman", "jakes bejoy", "gopi sundar", "ks harisankar", "k.s. harisankar", "vidyasagar", "vineeth sreenivasan", "yesudas", "m.g. sreekumar", "dabzee", "muzikk247", "satyam audios", "manorama music")),
    TELUGU("Telugu", listOf("telugu", "tollywood", "thaman", "dsp", "devi sri prasad", "keeravani", "m.m. keeravani", "anurag kulkarni", "ram miriyala", "mickey j meyer", "mani sharma", "manisharma", "aditya music", "lahari music", "mango music")),
    KANNADA("Kannada", listOf("kannada", "sandalwood", "ravi basrur", "charan raj", "ajaneesh", "b ajaneesh loknath", "arjun janya", "vasuki vaibhav", "raghu dixit", "v harikrishna", "sanjith hegde", "anand audio")),
    HINDI("Hindi", listOf("hindi", "bollywood", "arijit singh", "pritam", "badshah", "neha kakkar", "tony kakkar", "vishal mishra", "jubin nautiyal", "sachet tandon", "atif aslam", "armaan malik", "sachin jigar", "sachin-jigar", "sonu nigam", "udit narayan", "alka yagnik", "lata mangeshkar", "kishore kumar", "yo yo", "honey singh", "himesh", "reshammiya", "mika singh", "tanishk", "tulsi kumar", "raftaar", "emiway", "mc stan", "anuv jain", "t-series", "tseries", "zee music", "sony music india", "yrf", "tips official", "desimelodies", "old is gold", "bhojpuri")),
    PUNJABI("Punjabi", listOf("punjabi", "punjab", "diljit dosanjh", "karan aujla", "shubh", "sidhu moose wala", "ap dhillon", "gurdas maan", "amrit maan", "jassi gill", "b praak", "jaani", "guru randhawa", "harrdy sandhu")),
    MARATHI("Marathi", listOf("marathi", "ajay atul", "avdhoot gupte", "swapnil bandodkar", "adarsh shinde")),
    BENGALI("Bengali", listOf("bengali", "bangla", "anupam roy", "somlata", "jeep ganguly")),
    GUJARATI("Gujarati", listOf("gujarati", "garba", "kinjal dave", "geeta rabari", "jignesh kaviraj")),
    ENGLISH("English", listOf("english", "pop hits", "hip hop", "taylor swift", "the weeknd", "drake", "ed sheeran", "billie eilish", "dua lipa", "post malone", "ariana grande", "bruno mars", "eminem", "coldplay", "imagine dragons", "sabrina carpenter", "billboard")),
    GLOBAL("Global", emptyList());

    companion object {
        fun fromNameOrNull(name: String?): MusicLanguage? {
            if (name.isNullOrBlank()) return null
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) || it.displayName.equals(name, ignoreCase = true) }
        }
    }
}
