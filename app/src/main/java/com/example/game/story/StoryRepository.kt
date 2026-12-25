package com.example.game.story

import com.example.game.model.DialogueChoice
import com.example.game.model.DialogueNode
import com.example.game.model.LoreNote
import com.example.game.model.StoryFlag

data class CharacterProfile(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val roleFa: String,
    val roleEn: String,
    val ageOrNatureFa: String,
    val ageOrNatureEn: String,
    val summaryFa: String,
    val summaryEn: String,
    val traitsFa: List<String>,
    val traitsEn: List<String>
) {
    fun role(isFa: Boolean) = if (isFa) roleFa else roleEn
    fun ageOrNature(isFa: Boolean) = if (isFa) ageOrNatureFa else ageOrNatureEn
    fun summary(isFa: Boolean) = if (isFa) summaryFa else summaryEn
    fun traits(isFa: Boolean) = if (isFa) traitsFa else traitsEn
}

data class ChapterInfo(
    val id: Int,
    val titleFa: String,
    val titleEn: String,
    val locationFa: String,
    val locationEn: String,
    val summaryFa: String,
    val summaryEn: String,
    val playableInSlice: Boolean
) {
    fun title(isFa: Boolean) = if (isFa) titleFa else titleEn
    fun location(isFa: Boolean) = if (isFa) locationFa else locationEn
    fun summary(isFa: Boolean) = if (isFa) summaryFa else summaryEn
}

data class PlaceholderAssetEntry(
    val categoryFa: String,
    val categoryEn: String,
    val assetName: String,
    val currentStatusFa: String,
    val currentStatusEn: String,
    val targetFileHint: String
) {
    fun category(isFa: Boolean) = if (isFa) categoryFa else categoryEn
    fun currentStatus(isFa: Boolean) = if (isFa) currentStatusFa else currentStatusEn
}

object StoryRepository {

    const val BEDROOM_BOX_CODE = "314"
    val LIBRARY_BOOK_SEQUENCE = listOf("MOON", "EYE", "KEY")

    val bedroomBoxHintsFa: List<String> = listOf(
        "راهنمای ۱: یادداشت روی میز تحریر را با دقت بخوانید؛ اعداد درون جمله‌ها پنهان شده‌اند.",
        "راهنمای ۲: به ترتیب «ضربه‌ها بر چوب»، «چشم بیدار» و «سایه‌های پشت در» توجه کنید.",
        "راهنمای ۳: رمز سه‌رقمی جعبه برنجی برابر است با: ۳ - ۱ - ۴."
    )

    val bedroomBoxHintsEn: List<String> = listOf(
        "Hint 1: Read the diary note on the writing desk carefully—the digits are hidden inside the verse.",
        "Hint 2: Follow the order: knocks on wood, the waking eye, and the shadows behind the door.",
        "Hint 3: The three-digit brass lockbox code is: 3 - 1 - 4."
    )

    val libraryPuzzleHintsFa: List<String> = listOf(
        "راهنمای ۱: یادداشت کتابدار روی میز مطالعه و صدای ضبط‌شده گرامافون ترتیب کتاب‌های نمادین را شرح می‌دهند.",
        "راهنمای ۲: ابتدا آسمان شب (ماه)، سپس نگاه بیدار (چشم)، و در پایان راه زیرزمین (کلید).",
        "راهنمای ۳: ترتیب درست انتخاب کتاب‌ها: ماه ← چشم ← کلید."
    )

    val libraryPuzzleHintsEn: List<String> = listOf(
        "Hint 1: Read the Librarian's ledger on the study desk and listen to the brass phonograph.",
        "Hint 2: First the night sky (Moon), then the waking gaze (Eye), finally the cellar lock (Key).",
        "Hint 3: The correct book sequence is: Moon → Eye → Key."
    )

    fun bedroomBoxHints(isFa: Boolean): List<String> = if (isFa) bedroomBoxHintsFa else bedroomBoxHintsEn
    fun libraryPuzzleHints(isFa: Boolean): List<String> = if (isFa) libraryPuzzleHintsFa else libraryPuzzleHintsEn

    val notes: Map<String, LoreNote> = mapOf(
        "note_bedroom_diary" to LoreNote(
            id = "note_bedroom_diary",
            titleFa = "برگه‌ی پاره‌شده از دفترچه",
            titleEn = "Torn Diary Page",
            locationFa = "مرحله ۱ — اتاق خواب (میز تحریر)",
            locationEn = "Chapter 1 — Bedroom (Writing Desk)",
            bodyFa = "اگر باز هم در این اتاق بیدار شدی، نترس... اما به سکوت راهرو اعتماد نکن.\n\n" +
                "کلید درِ بلوطی را داخل جعبه برنجی قفل کردم تا «او» پیدایش نکند. رمز را فقط با نشانه حفظ کن:\n" +
                "«سه ضربه بر چوبِ در، یک چشم که در تاریکی بیدار است، و چهار سایه که پشت دیوار گوش می‌ایستند.»\n\n" +
                "میبل را تنها نگذار، اما هرچه می‌گوید را بدون پرسش نپذیر.",
            bodyEn = "If you wake up in this room again, don't panic... but never trust the silence of the hallway.\n\n" +
                "I locked the oak door key inside the brass box so 'he' couldn't find it. Remember the code only by its signs:\n" +
                "\"Three knocks upon the wood, one eye awake in the dark, and four shadows listening behind the wall.\"\n\n" +
                "Don't leave Mabel behind, yet never accept everything she says without question.",
            clueSummaryFa = "سرنخ رمز جعبه برنجی اتاق خواب: ۳ ضربه، ۱ چشم، ۴ سایه (۳۱۴).",
            clueSummaryEn = "Bedroom brass lockbox clue: 3 knocks, 1 eye, 4 shadows (314)."
        ),
        "note_mabel_origin" to LoreNote(
            id = "note_mabel_origin",
            titleFa = "یادداشت آزمایش شماره ۷",
            titleEn = "Experiment No. 7 Note",
            locationFa = "مرحله ۲ — راهروی تاریک (میز کنسول)",
            locationEn = "Chapter 2 — Dark Hallway (Console Table)",
            bodyFa = "آزمایش شماره هفت — ثبت خصوصی:\n\n" +
                "انتقال پیوند بینایی به عروسک چینی تصادفی نبود. او حالا چیزهایی را پشت دیوارها می‌بیند که چشم عادی نمی‌تواند ببیند؛ از جمله نشانه‌های سرخ کنار دریچهٔ باریک انباری.\n\n" +
                "اما عروسک فقط یک ابزار نیست. هر بار که صاحبش به او اعتماد می‌کند، صدای رباتیکش واضح‌تر می‌شود... و مرز میان کمک و هدایت عمدی باریک‌تر.",
            bodyEn = "Experiment No. 7 — Private Log:\n\n" +
                "Transferring the sight-bond into the porcelain doll was no accident. She now perceives markings behind walls that ordinary sight cannot—including the crimson runes near the narrow utility vent.\n\n" +
                "Yet the doll is more than a tool. Every time her owner trusts her, her static voice grows clearer... and the line between help and deliberate guidance grows thinner.",
            clueSummaryFa = "میبل از دریچهٔ باریک عبور می‌کند و نشانه‌های سرخ را می‌بیند؛ انتقال چشم تصادفی نبوده است.",
            clueSummaryEn = "Mabel crawls through narrow vents and sees crimson runes; the eye bond was deliberate."
        ),
        "note_library_symbols" to LoreNote(
            id = "note_library_symbols",
            titleFa = "دفتر ثبت کتابدار عمارت",
            titleEn = "Manor Librarian's Ledger",
            locationFa = "مرحله ۳ — کتابخانه (میز مطالعه)",
            locationEn = "Chapter 3 — The Library (Study Table)",
            bodyFa = "۱۴ آبان — قفل مخفی پله‌های زیرزمین را به سه جلدِ چرمی روی میزِ تالار وصل کردم تا ناظر هرگز به آزمایشگاه نرسد.\n\n" +
                "ترتیب فشردن کتاب‌ها را از روی شعر شبانه به خاطر بسپار:\n" +
                "«نخست ماه در آسمانِ خاموش طلوع می‌کند؛\n" +
                "سپس چشمِ بیدار در عروسک می‌درخشد؛\n" +
                "و سرانجام کلیدِ زیرزمین از قفسه رها می‌شود.»\n\n" +
                "هشدار: گرامافون هنوز آخرین پیامِ عروسک‌ساز را در خود نگه داشته است.",
            bodyEn = "Nov 5 — I wired the hidden basement key release to the three leather-bound tomes on the reading lectern so The Watcher could never reach the cellar.\n\n" +
                "Remember the sequence from the lullaby:\n" +
                "\"First rises the Moon in the quiet sky;\n" +
                "Next opens the waking Eye within the porcelain;\n" +
                "Last falls the Key to the cellar below.\"\n\n" +
                "Warning: The brass phonograph still holds the Dollmaker's final recording.",
            clueSummaryFa = "ترتیب معمای کتاب‌های کتابخانه: ماه ← چشم ← کلید.",
            clueSummaryEn = "Library book puzzle sequence: Moon → Eye → Key."
        ),
        "note_basement_truth" to LoreNote(
            id = "note_basement_truth",
            titleFa = "سند پیوند بینایی (آزمایشگاه زیرزمین)",
            titleEn = "Sight-Bond Dossier (Basement Lab)",
            locationFa = "مرحله ۴ — زیرزمین (میز آزمایشگاه)",
            locationEn = "Chapter 4 — The Basement (Lab Desk)",
            bodyFa = "پرونده محرمانه — زیرزمین تأسیسات:\n\n" +
                "ناظر موجودی است که در تاریکیِ کامل شکار می‌کند، اما با طلسمِ آینه و نورِ پیوندشده گیج می‌شود. برای نجات الی، پیوندِ یکی از چشمانش به‌طور نمادین به قلبِ چینیِ میبل منتقل شد تا عروسک همواره نگهبان و دیده‌بانِ او باشد.\n\n" +
                "اما عمارت قفل مغناطیسی اتاق عروسک‌ها را با قطع برق بسته است. دو فیوزِ سرامیکی در بخش لوله‌ها و انبار دیگ‌خانه جا مانده‌اند. به محض وصل شدن برق تابلو، صدای ژنراتور «ناظر» را به زیرزمین خواهد کشاند!",
            bodyEn = "Confidential Dossier — Utility Basement:\n\n" +
                "The Watcher hunts in total darkness, yet recoils from light bound to a living gaze. To protect Lily, a symbolic sight-bond linked one of her eyes to Mabel's porcelain core so the doll could watch the dark on her behalf.\n\n" +
                "The manor's magnetic seal on the Doll Room failed when power dropped. Two ceramic fuses remain among the pipes and boiler rack. The moment the breaker restores power, the generator noise will draw The Watcher straight into the basement!",
            clueSummaryFa = "پیوند چشم برای محافظت از الی طراحی شد؛ با نصب ۲ فیوز در تابلو برق، درِ اتاق عروسک‌ها باز می‌شود.",
            clueSummaryEn = "The eye-bond was meant to protect Lily; install 2 ceramic fuses to unlock the Doll Room."
        ),
        "note_doll_room_past" to LoreNote(
            id = "note_doll_room_past",
            titleFa = "دفترچه کارگاه عروسک‌ساز",
            titleEn = "Dollmaker's Workshop Journal",
            locationFa = "مرحله ۵ — اتاق عروسک‌ها (میز کار)",
            locationEn = "Chapter 5 — The Doll Room (Workbench)",
            bodyFa = "شش عروسکِ اول بی‌جان ماندند؛ تنها شماره هفت—میبل—با پاپیون زرشکی بیدار شد. اما بیداری بهایی داشت: او هم خاطراتِ الی را حس می‌کند و هم میلِ عمارت به نگه داشتنِ او را.\n\n" +
                "اگر الی چشم‌بسته هرچه میبل می‌گوید را بپذیرد، عروسک جای او را می‌گیرد. اگر او را با خشم رها کند، چرخه دوباره در اتاق خواب آغاز می‌شود. تنها زمانی که الی حقیقتِ پیوند را بداند و با آگاهی با میبل روبه‌رو شود، طلسمِ این خانه می‌شکند.",
            bodyEn = "The first six porcelain shells remained lifeless; only Number Seven—Mabel of the crimson bow—awakened. Yet awakening carried a price: she feels both Lily's memories and the manor's hunger to keep her.\n\n" +
                "If Lily obeys Mabel blindly, the doll claims her place. If Lily abandons her in fear, the cycle resets in the bedroom. Only when Lily uncovers the full truth and confronts Mabel with clarity can the manor's spell break.",
            clueSummaryFa = "شش عروسک دیگر نمونه‌های اولیه بودند؛ دانستن حقیقت و انتخاب آگاهانه در برابر میبل سرنوشت نهایی را تعیین می‌کند.",
            clueSummaryEn = "Six silent dolls were early prototypes; confronting Mabel with full knowledge breaks the manor's cycle."
        ),
        "note_vault_secret" to LoreNote(
            id = "note_vault_secret",
            titleFa = "پرونده محرمانه: چهار سرنوشت عمارت",
            titleEn = "Classified File: The Four Fates",
            locationFa = "بایگانی پنهان (دارای اسپویل)",
            locationEn = "Hidden Archive (Spoilers)",
            bodyFa = "هر شش مرحلهٔ بازی اکنون به یکی از چهار پایان قابل‌بازی در سرسرای خروجی متصل می‌شوند:\n\n" +
                "۱) فرار (THE ESCAPE): گریز از درهای بزرگ عمارت، در حالی که صدای میبل هنوز در تاریکی همراه الی است.\n" +
                "۲) خیانت (THE BETRAYAL): اعتماد بیش‌ازحد و همراهی بی‌چون‌وچرا با میبل در مرحلهٔ ششم.\n" +
                "۳) حقیقت (THE TRUTH): کشف یادداشت‌های زیرزمین و اتاق عروسک‌ها و مطالبهٔ حقیقتِ پیوند در آستانهٔ خروج.\n" +
                "۴) چرخه (THE LOOP): بی‌اعتمادی و رها کردن میبل در سرسرا که الی را دوباره به تخت خوابِ مرحله اول بازمی‌گرداند.",
            bodyEn = "All six chapters culminate at the Grand Exit Foyer in one of four playable endings:\n\n" +
                "1) THE ESCAPE: Fleeing through the manor doors while Mabel's static voice still lingers behind Lily.\n" +
                "2) THE BETRAYAL: Placing blind trust in Mabel and taking her along without uncovering the truth.\n" +
                "3) THE TRUTH: Discovering the Basement & Doll Room files and demanding the truth of the eye-bond at the exit.\n" +
                "4) THE LOOP: Rejecting and abandoning Mabel in the foyer, resetting Lily back to the bedroom.",
            clueSummaryFa = "راهنمای کامل شرایط باز شدن چهار پایان اصلی بازی در مرحله ششم.",
            clueSummaryEn = "Complete unlock conditions for all four Chapter 6 endings.",
            isSpoiler = true
        )
    )

    fun mabelFirstDialogue(): DialogueNode = DialogueNode(
        id = "mabel_intro",
        speakerFa = "میبل (Mabel)",
        speakerEn = "Mabel",
        isMabel = true,
        textFa = "«بـ... بیدار شدی، الی؟ تق‌تق... صدایش را می‌شنوی؟ هنوز پشت در است. چشم تو... اینجا خیلی واضح می‌بیند. کمکم را می‌خواهی تا از این اتاق بیرون برویم؟»",
        textEn = "\"Y-you're awake, Lily? Krrt... Do you hear him? Still outside the door. Your eye... sees so clearly from here. Do you want my help to leave this room?\"",
        choices = listOf(
            DialogueChoice(
                id = "trust_mabel",
                labelFa = "«آره میبل... لطفاً کمکم کن از اینجا بریم.»",
                labelEn = "\"Yes Mabel... please help me get out of here.\"",
                trustDelta = +15,
                grantedFlag = StoryFlag.TRUSTED_MABEL_CHOICE,
                mabelReplyFa = "«خوب است... خیلی خوب است. روی میز را بگرد. اعداد داخل کلمه‌ها پنهان‌اند. اما عجله کن... پاهایش نزدیک می‌شود.»",
                mabelReplyEn = "\"Good... very good. Check the writing desk. The numbers hide inside the words. Hurry... his footsteps draw closer.\""
            ),
            DialogueChoice(
                id = "cautious_mabel",
                labelFa = "«چشم من دست تو چیکار می‌کنه؟ اول بگو اینجا کجاست.»",
                labelEn = "\"Why do you have my eye? Tell me where we are first.\"",
                trustDelta = -10,
                grantedFlag = StoryFlag.DOUBTED_MABEL_CHOICE,
                mabelReplyFa = "«خِش... پرسش‌های زیادی می‌پرسی، الی. شاید خودت این‌طور خواسته باشی... شاید هم نه. کلید درِ اتاق داخل جعبهٔ روی میز است.»",
                mabelReplyEn = "\"Kshh... So many questions, Lily. Maybe you wanted it this way... maybe not. The bedroom key is inside the brass box on the desk.\""
            )
        )
    )

    fun mabelHallwayDialogue(mood: MabelMood): DialogueNode {
        val lineFa = when (mood) {
            MabelMood.WARM -> "«هیس... آرام راه برو. آن دریچهٔ باریک سمت چپ را می‌بینی؟ تو جا نمی‌شوی، اما من می‌توانم از آن رد شوم و کلید کتابخانه را بیاورم. چشم ما آنجا چیزی سرخ می‌بیند.»"
            MabelMood.NEUTRAL -> "«درِ کتابخانه قفل است. پشت نرده‌های سمت چپ کلیدی افتاده... اگر کنترل را به من بدهی، از شکاف عبور می‌کنم.»"
            MabelMood.DISTANT -> "«چرا می‌لرزی؟ در کمدها قایم شو اگر صدایش آمد. کلید پشت آن دریچهٔ باریک است... البته اگر هنوز به من اجازه بدهی نزدیک شوم.»"
            MabelMood.UNSETTLING -> "«خِش... صدای دویدنت را می‌شنود، الی. می‌خواهی باز هم تنهایی امتحان کنی، یا می‌گذاری من از دریچه رد شوم؟»"
        }
        val lineEn = when (mood) {
            MabelMood.WARM -> "\"Shh... walk softly. See that narrow vent on the left? You won't fit, but I can slip through and fetch the library key. Our eye sees something crimson in there.\""
            MabelMood.NEUTRAL -> "\"The library door is locked. There's a key behind the bars on the left... let me take control and I'll crawl through the gap.\""
            MabelMood.DISTANT -> "\"Why are you trembling? Hide in the wardrobes if you hear him. The key is behind that narrow vent... if you still let me help.\""
            MabelMood.UNSETTLING -> "\"Kshh... He hears you running, Lily. Want to keep trying alone, or will you let me pass through the vent?\""
        }
        return DialogueNode(
            id = "mabel_hallway_hint",
            speakerFa = "میبل (Mabel)",
            speakerEn = "Mabel",
            isMabel = true,
            textFa = lineFa,
            textEn = lineEn,
            choices = emptyList()
        )
    }

    fun libraryPhonographDialogue(): DialogueNode = DialogueNode(
        id = "library_phonograph",
        speakerFa = "نوار صوتی قدیمی (گرامافون)",
        speakerEn = "Old Phonograph Recording",
        isMabel = false,
        textFa = "«خِش... الی، اگر این صدا را می‌شنوی، حافظه‌ات هنوز برنگشته است. قفسهٔ نمادها را با ترتیب ماه، چشم و کلید بگشا و به زیرزمین برو. " +
            "اما حواست به میبل باشد... چشمی که درون اوست حقیقت را می‌بیند، اما عمارت مدام در گوشش نجوا می‌کند.»",
        textEn = "\"Kshh... Lily, if you are hearing this, your memory hasn't returned yet. Unlock the symbol lectern in the order of Moon, Eye, and Key, then descend to the Basement. " +
            "Watch Mabel closely... the eye inside her sees truth, yet the manor never stops whispering to her.\""
    )

    fun mabelDollRoomDialogue(mood: MabelMood): DialogueNode {
        val introFa = when (mood) {
            MabelMood.WARM -> "«به خواهرهای ساکتِ من نگاه کن، الی... هیچ‌کدامشان نتوانستند بیدار شوند، جز من. چون تو به من اعتماد کردی. کلید سرسرای خروجی دست من است. قبل از اینکه در را باز کنیم، بگو: هنوز باور داری من کنار تو هستم؟»"
            MabelMood.NEUTRAL -> "«شش عروسکِ دیگر روی قفسه‌ها نشسته‌اند و فقط نگاه می‌کنند. من تنها کسی بودم که چشمِ تو بیدارش کرد. کلیدِ سرسرا پیش من است... اما قبل از گرفتن آن، باید تصمیم بگیری دربارهٔ من چه فکری می‌کنی.»"
            MabelMood.DISTANT, MabelMood.UNSETTLING -> "«خِش... پس بالاخره اتاقِ تولد من را دیدی، الی. فکر می‌کردی فقط یک اسباب‌بازیِ شکسته‌ام؟ کلید سرسرای خروجی اینجاست... ولی بگو، واقعاً از من می‌ترسی؟»"
        }
        val introEn = when (mood) {
            MabelMood.WARM -> "\"Look at my silent sisters, Lily... none of them could wake except me, because you trusted me. I hold the Grand Foyer key. Before we open the exit, tell me: do you still believe I'm on your side?\""
            MabelMood.NEUTRAL -> "\"Six other dolls sit on the shelves, staring in silence. Only I woke when your eye found me. I have the Foyer key... but before you take it, decide what you truly think of me.\""
            MabelMood.DISTANT, MabelMood.UNSETTLING -> "\"Kshh... So you finally found where I was made, Lily. Did you think I was just a broken toy? The Foyer key is right here... tell me honestly, are you afraid of me?\""
        }
        return DialogueNode(
            id = "mabel_doll_room_test",
            speakerFa = "میبل — اتاق عروسک‌ها",
            speakerEn = "Mabel — The Doll Room",
            isMabel = true,
            textFa = introFa,
            textEn = introEn,
            choices = listOf(
                DialogueChoice(
                    id = "doll_room_trust",
                    labelFa = "«بله میبل، تا اینجا نجاتم دادی. با هم از عمارت بیرون می‌رویم.»",
                    labelEn = "\"Yes Mabel, you saved me. We're leaving this manor together.\"",
                    trustDelta = +18,
                    grantedFlag = StoryFlag.DOLL_ROOM_CHOICE_MADE,
                    mabelReplyFa = "«خوب است... کلید سرسرا مال توست، الی. خیلی زود همه‌چیز تمام می‌شود.»",
                    mabelReplyEn = "\"Good... the Foyer key is yours, Lily. Soon everything will be settled.\""
                ),
                DialogueChoice(
                    id = "doll_room_truth",
                    labelFa = "«تو برای محافظت از من ساخته شدی، اما این عمارت تو را تغییر داده. کلید را بده.»",
                    labelEn = "\"You were made to protect me, yet this house twisted you. Give me the key.\"",
                    trustDelta = -5,
                    grantedFlag = StoryFlag.DOLL_ROOM_CHOICE_MADE,
                    mabelReplyFa = "«خِش... پس پرونده‌های زیرزمین را خوانده‌ای! کلید را بگیر... در سرسرای خروجی حقیقت را می‌فهمیم.»",
                    mabelReplyEn = "\"Kshh... So you read the basement files! Take the key... at the Exit Foyer we'll face the truth.\""
                ),
                DialogueChoice(
                    id = "doll_room_reject",
                    labelFa = "«به تو اعتمادی ندارم! کلید را بده و از من دور بمان.»",
                    labelEn = "\"I don't trust you at all! Hand over the key and stay away from me.\"",
                    trustDelta = -22,
                    grantedFlag = StoryFlag.DOLL_ROOM_CHOICE_MADE,
                    mabelReplyFa = "«اگر می‌خواهی تنها بروی، برو الی... اما عمارت هرگز تنهایی‌ها را رها نمی‌کند. کلید روی پایه است.»",
                    mabelReplyEn = "\"Go alone if you wish, Lily... but the manor never lets the lonely leave. The key is yours.\""
                )
            )
        )
    }

    fun finalManorExitDialogue(hasTruthClues: Boolean): DialogueNode = DialogueNode(
        id = "final_manor_exit",
        speakerFa = "آستانهٔ درِ خروجی عمارت",
        speakerEn = "Threshold of the Grand Exit",
        isMabel = true,
        textFa = "درهای بلندِ خروجی پیش روی توست و قدم‌های سنگینِ «ناظر» پشت ستون‌ها می‌پیچد. میبل در آستانه ایستاده و چشمِ کهربایی‌اش به تو خیره شده است:\n" +
            "«لحظهٔ آخر است، الی... با من و چشمِ خودت چه می‌کنی؟»",
        textEn = "The towering exit doors stand before you as The Watcher's heavy steps thunder behind the stone columns. Mabel waits on the threshold, her amber eye fixed on you:\n" +
            "\"This is the final moment, Lily... what will you do with me and your lost eye?\"",
        choices = listOf(
            DialogueChoice(
                id = "final_take_mabel",
                labelFa = "میبل را در آغوش بگیر و هر دو با هم از در خارج شوید",
                labelEn = "Hold Mabel close and walk out the doors together",
                trustDelta = +10,
                grantedFlag = StoryFlag.FINAL_CHOICE_TAKE_MABEL,
                mabelReplyFa = "«دستم را رها نکن، الی...»",
                mabelReplyEn = "\"Don't let go of my hand, Lily...\""
            ),
            DialogueChoice(
                id = "final_demand_truth",
                labelFa = if (hasTruthClues) {
                    "نام واقعی پیمان عروسک‌ساز را بگو و حقیقت پیوند چشم را بشکن"
                } else {
                    "از میبل بخواه پیش از خروج حقیقت را بگوید"
                },
                labelEn = if (hasTruthClues) {
                    "Speak the Dollmaker's pact and break the eye-bond truthfully"
                } else {
                    "Demand Mabel tell you the truth before opening the doors"
                },
                trustDelta = 0,
                grantedFlag = StoryFlag.FINAL_CHOICE_DEMAND_TRUTH,
                mabelReplyFa = "«تو... بالاخره یادت آمد، الی...»",
                mabelReplyEn = "\"You... finally remembered, Lily...\""
            ),
            DialogueChoice(
                id = "final_leave_mabel",
                labelFa = "میبل را پشت سر بگذار و به تنهایی درهای عمارت را باز کن",
                labelEn = "Leave Mabel behind and push open the exit doors alone",
                trustDelta = -15,
                grantedFlag = StoryFlag.FINAL_CHOICE_LEAVE_MABEL,
                mabelReplyFa = "«نه، الی! بدون چشمِ خودت هیچ‌وقت راهِ واقعی را پیدا نمی‌کنی...»",
                mabelReplyEn = "\"No, Lily! Without your eye you will never find the real road...\""
            )
        )
    )

    val mirrorReflectionDialogue = DialogueNode(
        id = "mirror_reflection",
        speakerFa = "الی (Lily)",
        speakerEn = "Lily",
        isMabel = false,
        textFa = "در آینهٔ ترک‌خورده نگاه می‌کنی... پارچه‌ای سفید و لکه‌دار روی یکی از چشم‌هایت بسته شده است. هیچ خاطره‌ای از دیشب نداری، اما حس می‌کنی چشم ازدست‌رفته‌ات هنوز جایی در همین اتاق به تو خیره شده است.",
        textEn = "You gaze into the cracked mirror... a stained white cloth is wrapped tightly over one eye. You remember nothing of last night, yet you can feel your missing eye watching you from somewhere inside this very room."
    )

    val characters: List<CharacterProfile> = listOf(
        CharacterProfile(
            id = "lily",
            nameFa = "الی",
            nameEn = "LILY",
            roleFa = "شخصیت اصلی و قابل‌کنترل",
            roleEn = "Protagonist & Playable Character",
            ageOrNatureFa = "دختربچه — حدود ۹ سال",
            ageOrNatureEn = "Young Girl — Approx. 9 years old",
            summaryFa = "در خانه‌ای قدیمی و غبارآلود بدون خاطرهٔ روشن از گذشته بیدار می‌شود. جای یکی از چشم‌هایش با پارچه‌ای سفید بسته شده و با چراغ‌قوه‌ای قدیمی باید در ۶ بخش عمارت حقیقت را کشف کند.",
            summaryEn = "Wakes inside a decaying Gothic manor with no clear memory of how she arrived. With one eye wrapped in white cloth and an antique brass flashlight, she explores all 6 wings of the manor to uncover the truth.",
            traitsFa = listOf("آسیب‌پذیر اما باهوش و مصمم", "توانایی مخفی شدن و حل معماهای چندلایه", "متکی بر نور محدود چراغ‌قوه"),
            traitsEn = listOf("Vulnerable yet clever and determined", "Stealth hiding and multi-layered puzzles", "Relies on limited flashlight battery")
        ),
        CharacterProfile(
            id = "mabel",
            nameFa = "میبل",
            nameEn = "MABEL",
            roleFa = "عروسک همراه و شخصیت مرموز",
            roleEn = "Companion Doll & Mysterious Guide",
            ageOrNatureFa = "عروسک قدیمی چینی/پارچه‌ای با پاپیون زرشکی",
            ageOrNatureEn = "Antique Porcelain Doll with Crimson Bow",
            summaryFa = "چشم واقعی الی درون صورت او قرار گرفته است. با صدایی خش‌دار و رباتیک سخن می‌گوید؛ از دریچه‌ها عبور می‌کند و در اتاق عروسک‌ها و سرسرای خروجی سرنوشت الی را می‌آزماید.",
            summaryEn = "Lily's real eye rests inside her porcelain face. Speaking in a raspy static voice, she crawls through vents and tests Lily's trust in the Doll Room and Grand Exit Foyer.",
            traitsFa = listOf("عبور از شکاف‌ها و دریچه‌های باریک", "دیدن نشانه‌های پنهان سرخ", "تأثیر مستقیم بر هر ۴ پایان داستانی"),
            traitsEn = listOf("Crawls through narrow vents and gaps", "Perceives hidden crimson runes", "Directly shapes all 4 story endings")
        ),
        CharacterProfile(
            id = "watcher",
            nameFa = "ناظر",
            nameEn = "THE WATCHER",
            roleFa = "دشمن اصلی عمارت",
            roleEn = "Primary Manor Stalker",
            ageOrNatureFa = "موجود بسیار بلندقد (۲.۸۵ متر)، لاغر و غیرطبیعی",
            ageOrNatureEn = "Impossibly Tall (2.85m), Gaunt Unnatural Entity",
            summaryFa = "در راهرو، زیرزمین و سرسرای خروجی پرسه می‌زند و به صدا و نور واکنش نشان می‌دهد. با انگشتان کشیده و صورت نامتقارن، شکارچیِ بی‌رحمِ تاریکی است.",
            summaryEn = "Stalks the Hallway, Damp Basement, and Grand Exit Foyer, reacting to noise and flashlight beams with elongated clawed arms and an asymmetric pale mask.",
            traitsFa = listOf("هوش مصنوعی ۶ حالته در ۳ منطقهٔ عمارت", "واکنش به دویدن، درها و ژنراتور برق", "محدود به دید مستقیم — پشت دیوار و ستون نمی‌بیند"),
            traitsEn = listOf("6-state AI across 3 manor zones", "Reacts to running, doors, and generator power", "Fair line-of-sight — blocked by walls and pillars")
        )
    )

    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(
            1,
            "مرحله اول: بیداری",
            "Chapter 1: AWAKENING",
            "اتاق خواب بزرگ ویکتوریایی",
            "Grand Victorian Bedroom",
            "پیدا کردن چراغ‌قوه، کشف آینه، گفت‌وگو با میبل و حل معمای جعبه برای باز کردن در اتاق.",
            "Find the flashlight, inspect the mirror, meet Mabel, and solve the brass lockbox to unlock the bedroom door.",
            true
        ),
        ChapterInfo(
            2,
            "مرحله دوم: راهروهای تاریک",
            "Chapter 2: THE HALLWAYS",
            "راهروی بزرگ گوتیک",
            "Grand Gothic Corridor",
            "رویارویی با ناظر، مخفی شدن در کمدها، کنترل میبل در دریچهٔ باریک و باز کردن درِ کتابخانه.",
            "Evade The Watcher, hide in wardrobes, possess Mabel inside the narrow vent, and unlock the Library.",
            true
        ),
        ChapterInfo(
            3,
            "مرحله سوم: کتابخانه",
            "Chapter 3: THE LIBRARY",
            "کتابخانه بزرگ و اتاق مطالعه",
            "Grand Library & Study",
            "شنیدن نوار صوتی گرامافون، خواندن دفتر کتابدار و حل معمای سه‌نمادی کتاب‌ها برای کلید زیرزمین.",
            "Play the antique phonograph, read the librarian's ledger, and solve the 3-symbol book puzzle for the Basement Key.",
            true
        ),
        ChapterInfo(
            4,
            "مرحله چهارم: زیرزمین",
            "Chapter 4: THE BASEMENT",
            "تأسیسات سنگی و آزمایشگاه متروکه",
            "Stone Utility & Abandoned Lab",
            "یافتن پروندهٔ پیوند چشم، جمع‌آوری ۲ فیوز سرامیکی، وصل برق تابلو و فرار از ناظر به سوی اتاق عروسک‌ها.",
            "Uncover the eye-bond dossier, find 2 ceramic fuses, restore breaker power, and evade The Watcher into the Doll Room.",
            true
        ),
        ChapterInfo(
            5,
            "مرحله پنجم: اتاق عروسک‌ها",
            "Chapter 5: THE DOLL ROOM",
            "کارگاه عروسک‌های چینی",
            "Porcelain Doll Workshop",
            "رویارویی با شش عروسک ساکت، کشف دفترچه عروسک‌ساز و آزمون سرنوشت‌ساز اعتماد به میبل.",
            "Walk among six silent workshop dolls, read the Dollmaker's journal, and face Mabel's pivotal trust test.",
            true
        ),
        ChapterInfo(
            6,
            "مرحله ششم: حقیقت نهایی",
            "Chapter 6: THE FINAL TRUTH",
            "سرسرای بزرگ خروجی عمارت",
            "Grand Manor Exit Foyer",
            "عبور مخفیانه از ستون‌های سرسرا در برابر ناظر و تصمیم نهایی برای یکی از چهار پایان اصلی.",
            "Sneak past The Watcher through the pillared foyer and make the final choice unlocking one of 4 endings.",
            true
        )
    )

    val placeholderAssets: List<PlaceholderAssetEntry> = listOf(
        PlaceholderAssetEntry(
            "بافت‌های HD سه‌بعدی محیط",
            "3D Environment Textures (512×512)",
            "ProceduralTextureBank (21 HD textures + UV tiling)",
            "تولید رویه‌ای باکیفیت بالا (۵۱۲×۵۱۲)",
            "High-Detail Procedural (512×512 + UV Tiling)",
            "assets/textures/damask_512.ktx2, bookshelf_512.ktx2 ..."
        ),
        PlaceholderAssetEntry(
            "مدل‌های سه‌بعدی واقعی‌تر شخصیت‌ها",
            "Smooth 3D Articulated Character Models",
            "CharacterRenderer (Sphere/Cylinder/Cone + Fresnel Rim)",
            "مش‌های منحنی و مفصل‌دار OpenGL ES 3.0",
            "Curved Articulated OpenGL ES 3.0 Meshes",
            "assets/models/mabel_rig.glb, watcher_rig.glb"
        ),
        PlaceholderAssetEntry(
            "صداگذاری و دیالوگ",
            "Audio & Voice SFX",
            "HorrorAudioEngine (Real-Time Synth)",
            "سنتز صدای زنده (آفلاین)",
            "Real-Time Procedural Synth (Offline)",
            "assets/audio/mabel_voice_*.ogg, watcher_step_*.ogg"
        ),
        PlaceholderAssetEntry(
            "تصاویر هنری منو و شخصیت‌ها",
            "Menu & Character Key Art",
            "Generated Gothic Key Art (5 images)",
            "پیاده‌سازی‌شده و آماده",
            "Implemented & Bundled",
            "res/drawable/img_*.jpg"
        )
    )
}
