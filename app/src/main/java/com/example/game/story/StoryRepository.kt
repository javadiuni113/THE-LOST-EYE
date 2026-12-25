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
    val ageOrNatureFa: String,
    val summaryFa: String,
    val traitsFa: List<String>
)

data class ChapterInfo(
    val id: Int,
    val titleFa: String,
    val titleEn: String,
    val locationFa: String,
    val summaryFa: String,
    val playableInSlice: Boolean
)

data class PlaceholderAssetEntry(
    val categoryFa: String,
    val assetName: String,
    val currentStatusFa: String,
    val targetFileHint: String
)

object StoryRepository {

    const val BEDROOM_BOX_CODE = "314"

    val bedroomBoxHints: List<String> = listOf(
        "راهنمای ۱: یادداشت روی میز تحریر را با دقت بخوانید؛ اعداد درون جمله‌ها پنهان شده‌اند.",
        "راهنمای ۲: به ترتیب «ضربه‌ها بر چوب»، «چشم بیدار» و «سایه‌های پشت در» توجه کنید.",
        "راهنمای ۳: رمز سه‌رقمی جعبه برنجی برابر است با: ۳ - ۱ - ۴."
    )

    val notes: Map<String, LoreNote> = mapOf(
        "note_bedroom_diary" to LoreNote(
            id = "note_bedroom_diary",
            titleFa = "برگه‌ی پاره‌شده از دفترچه",
            locationFa = "اتاق خواب — میز تحریر",
            bodyFa = "اگر باز هم در این اتاق بیدار شدی، نترس... اما به سکوت راهرو اعتماد نکن.\n\n" +
                "کلید درِ بلوطی را داخل جعبه برنجی قفل کردم تا «او» پیدایش نکند. رمز را فقط با نشانه حفظ کن:\n" +
                "«سه ضربه بر چوبِ در، یک چشم که در تاریکی بیدار است، و چهار سایه که پشت دیوار گوش می‌ایستند.»\n\n" +
                "میبل را تنها نگذار، اما هرچه می‌گوید را بدون پرسش نپذیر.",
            clueSummaryFa = "سرنخ رمز جعبه برنجی اتاق خواب: ۳ ضربه، ۱ چشم، ۴ سایه (۳۱۴)."
        ),
        "note_mabel_origin" to LoreNote(
            id = "note_mabel_origin",
            titleFa = "یادداشت مچاله‌شده در راهرو",
            locationFa = "راهروی تاریک — میز کنسول",
            bodyFa = "آزمایش شماره هفت — ثبت خصوصی:\n\n" +
                "انتقال پیوند بینایی به عروسک چینی تصادفی نبود. او حالا چیزهایی را پشت دیوارها می‌بیند که چشم عادی نمی‌تواند ببیند؛ از جمله نشانه‌های سرخ کنار دریچهٔ باریک انباری.\n\n" +
                "اما عروسک فقط یک ابزار نیست. هر بار که صاحبش به او اعتماد می‌کند، صدای رباتیکش واضح‌تر می‌شود... و مرز میان کمک و هدایت عمدی باریک‌تر.",
            clueSummaryFa = "میبل می‌تواند از دریچهٔ باریک راهرو عبور کند و نشانه‌های پنهان سرخ را ببیند؛ انتقال چشم تصادفی نبوده است.",
            isSpoiler = false
        ),
        "note_vault_secret" to LoreNote(
            id = "note_vault_secret",
            titleFa = "پرونده محرمانه: چهار سرنوشت عمارت",
            locationFa = "بایگانی پنهان (دارای اسپویل)",
            bodyFa = "این عمارت بسته به میزان اعتماد الی به میبل و سرنخ‌هایی که کشف می‌کند، چهار سرانجام متفاوت دارد: فرار ناآرام (THE ESCAPE)، خیانت (THE BETRAYAL)، حقیقت پیوند چشم (THE TRUTH) و گرفتاری در چرخهٔ تکرار (THE LOOP).\n\n" +
                "در فازهای بعدی، مراحل کتابخانه، زیرزمین، اتاق عروسک‌ها و حقیقت نهایی این پرچم‌های داستانی را به پایان قطعی متصل خواهند کرد.",
            clueSummaryFa = "نمای کلی ساختار چهار پایان بازی و تأثیر پرچم‌های داستانی.",
            isSpoiler = true
        )
    )

    fun mabelFirstDialogue(): DialogueNode = DialogueNode(
        id = "mabel_intro",
        speakerFa = "میبل (Mabel)",
        isMabel = true,
        textFa = "«بـ... بیدار شدی، الی؟ تق‌تق... صدایش را می‌شنوی؟ هنوز پشت در است. چشم تو... اینجا خیلی واضح می‌بیند. کمکم را می‌خواهی تا از این اتاق بیرون برویم؟»",
        choices = listOf(
            DialogueChoice(
                id = "trust_mabel",
                labelFa = "«آره میبل... لطفاً کمکم کن از اینجا بریم.»",
                trustDelta = +15,
                grantedFlag = StoryFlag.TRUSTED_MABEL_CHOICE,
                mabelReplyFa = "«خوب است... خیلی خوب است. روی میز را بگرد. اعداد داخل کلمه‌ها پنهان‌اند. اما عجله کن... پاهایش نزدیک می‌شود.»"
            ),
            DialogueChoice(
                id = "cautious_mabel",
                labelFa = "«چشم من دست تو چیکار می‌کنه؟ اول بگو اینجا کجاست.»",
                trustDelta = -10,
                grantedFlag = StoryFlag.DOUBTED_MABEL_CHOICE,
                mabelReplyFa = "«خِش... پرسش‌های زیادی می‌پرسی، الی. شاید خودت این‌طور خواسته باشی... شاید هم نه. کلید درِ اتاق داخل جعبهٔ روی میز است.»"
            )
        )
    )

    fun mabelHallwayDialogue(mood: MabelMood): DialogueNode {
        val line = when (mood) {
            MabelMood.WARM -> "«هیس... آرام راه برو. آن دریچهٔ باریک سمت چپ را می‌بینی؟ تو جا نمی‌شوی، اما من می‌توانم از آن رد شوم و کلید کتابخانه را بیاورم. چشم ما آنجا چیزی سرخ می‌بیند.»"
            MabelMood.NEUTRAL -> "«درِ کتابخانه قفل است. پشت نرده‌های سمت چپ کلیدی افتاده... اگر کنترل را به من بدهی، از شکاف عبور می‌کنم.»"
            MabelMood.DISTANT -> "«چرا می‌لرزی؟ در کمدها قایم شو اگر صدایش آمد. کلید پشت آن دریچهٔ باریک است... البته اگر هنوز به من اجازه بدهی نزدیک شوم.»"
            MabelMood.UNSETTLING -> "«خِش... صدای دویدنت را می‌شنود، الی. می‌خواهی باز هم تنهایی امتحان کنی، یا می‌گذاری من از دریچه رد شوم؟»"
        }
        return DialogueNode(
            id = "mabel_hallway_hint",
            speakerFa = "میبل (Mabel)",
            isMabel = true,
            textFa = line,
            choices = emptyList()
        )
    }

    val mirrorReflectionDialogue = DialogueNode(
        id = "mirror_reflection",
        speakerFa = "الی (Lily)",
        isMabel = false,
        textFa = "در آینهٔ ترک‌خورده نگاه می‌کنی... پارچه‌ای سفید و لکه‌دار روی یکی از چشم‌هایت بسته شده است. هیچ خاطره‌ای از دیشب نداری، اما حس می‌کنی چشم ازدست‌رفته‌ات هنوز جایی در همین اتاق به تو خیره شده است."
    )

    val characters: List<CharacterProfile> = listOf(
        CharacterProfile(
            id = "lily",
            nameFa = "الی",
            nameEn = "LILY",
            roleFa = "شخصیت اصلی و قابل‌کنترل",
            ageOrNatureFa = "دختربچه — حدود ۹ سال",
            summaryFa = "در خانه‌ای قدیمی و غبارآلود بدون خاطرهٔ روشن از گذشته بیدار می‌شود. جای یکی از چشم‌هایش با پارچه‌ای سفید بسته شده و با چراغ‌قوه‌ای قدیمی باید راه خروج و حقیقت را پیدا کند.",
            traitsFa = listOf("آسیب‌پذیر اما باهوش و مصمم", "توانایی مخفی شدن و حل معما", "متکی بر نور محدود چراغ‌قوه")
        ),
        CharacterProfile(
            id = "mabel",
            nameFa = "میبل",
            nameEn = "MABEL",
            roleFa = "عروسک همراه و شخصیت مرموز",
            ageOrNatureFa = "عروسک قدیمی چینی/پارچه‌ای با پاپیون زرشکی",
            summaryFa = "چشم واقعی الی درون صورت او قرار گرفته است. با صدایی خش‌دار و رباتیک سخن می‌گوید؛ گاهی الی را نجات می‌دهد و گاهی انگیزه‌هایش در هاله‌ای از شک فرو می‌رود.",
            traitsFa = listOf("عبور از شکاف‌ها و دریچه‌های باریک", "دیدن نشانه‌های پنهان سرخ", "واکنش پویا به میزان اعتماد بازیکن")
        ),
        CharacterProfile(
            id = "watcher",
            nameFa = "ناظر",
            nameEn = "THE WATCHER",
            roleFa = "دشمن اصلی عمارت",
            ageOrNatureFa = "موجود بلندقد، لاغر و غیرطبیعی",
            summaryFa = "در راهروهای تاریک پرسه می‌زند و به صدا و نور واکنش نشان می‌دهد. حضورش ابتدا با صدای قدم‌های سنگین و سایه‌ای کشیده در مه احساس می‌شود.",
            traitsFa = listOf("هوش مصنوعی ۶ حالته (گشت‌زنی تا تعقیب)", "واکنش به دویدن و صدای درها", "محدود به دید مستقیم — پشت دیوار نمی‌بیند")
        )
    )

    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(1, "مرحله اول: بیداری", "AWAKENING", "اتاق خواب قدیمی", "پیدا کردن چراغ‌قوه، کشف آینه، گفت‌وگو با میبل و حل معمای جعبه برای باز کردن در اتاق.", true),
        ChapterInfo(2, "مرحله دوم: راهروهای تاریک", "THE HALLWAYS", "راهروی اصلی عمارت", "رویارویی با ناظر، مخفی شدن در کمدها، کنترل موقت میبل در دریچهٔ باریک و رسیدن به درِ کتابخانه.", true),
        ChapterInfo(3, "مرحله سوم: کتابخانه", "THE LIBRARY", "کتابخانه و اتاق مطالعه", "برنامه‌ریزی‌شده برای فاز ۳ — کشف یادداشت‌های گذشته و معمای قفسه‌های کتاب.", false),
        ChapterInfo(4, "مرحله چهارم: زیرزمین", "THE BASEMENT", "تأسیسات و آزمایشگاه متروکه", "برنامه‌ریزی‌شده برای فاز ۳ — معمای فیوز برق و کشف حقیقت انتقال چشم.", false),
        ChapterInfo(5, "مرحله پنجم: اتاق عروسک‌ها", "THE DOLL ROOM", "اتاق عروسک‌های قدیمی", "برنامه‌ریزی‌شده برای فاز ۳ — آزمون بزرگ اعتماد به میبل.", false),
        ChapterInfo(6, "مرحله ششم: حقیقت نهایی", "THE FINAL TRUTH", "خروجی عمارت", "برنامه‌ریزی‌شده برای فاز ۳ — مواجهه پایانی و فعال شدن یکی از ۴ پایان.", false)
    )

    val placeholderAssets: List<PlaceholderAssetEntry> = listOf(
        PlaceholderAssetEntry("بافت‌های سه‌بعدی محیط", "ProceduralTextureBank (14 textures)", "تولید رویه‌ای (Placeholder باکیفیت)", "assets/textures/wallpaper_damask.ktx2 ..."),
        PlaceholderAssetEntry("مدل‌های سه‌بعدی شخصیت", "Mabel & Watcher Articulated Primitives", "مدل ترکیبی سه‌بعدی (Placeholder)", "assets/models/mabel_rig.glb, watcher_rig.glb"),
        PlaceholderAssetEntry("صداگذاری و دیالوگ", "HorrorAudioEngine (Real-Time Synth)", "صدای سنتز شده آزمایشی (Placeholder)", "assets/audio/mabel_voice_*.ogg, watcher_step_*.ogg"),
        PlaceholderAssetEntry("تصاویر هنری منو و شخصیت‌ها", "Generated Gothic Key Art (5 images)", "پیاده‌سازی‌شده و آماده", "res/drawable/img_*.jpg")
    )
}
