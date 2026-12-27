package com.skillcircle.data

import com.skillcircle.backend.SkillTaxonomyRow
import com.skillcircle.model.ChatMessage
import com.skillcircle.model.ChatThread
import com.skillcircle.model.CommunityGroup
import com.skillcircle.model.Course
import com.skillcircle.model.ExploreArticle
import com.skillcircle.model.HistoryItem
import com.skillcircle.model.Mentor
import com.skillcircle.model.ScheduleInviteState
import com.skillcircle.model.ScheduledClass
import com.skillcircle.model.SwapEntry
import com.skillcircle.model.SwapStatus
import com.skillcircle.model.WorkshopItem
import com.skillcircle.resources.Res
import com.skillcircle.resources.article_books
import com.skillcircle.resources.article_internships
import com.skillcircle.resources.avatar_3d_blonde
import com.skillcircle.resources.avatar_3d_bun
import com.skillcircle.resources.avatar_3d_curly
import com.skillcircle.resources.avatar_3d_hijab
import com.skillcircle.resources.avatar_designer_1
import com.skillcircle.resources.avatar_designer_2
import com.skillcircle.resources.avatar_designer_3
import com.skillcircle.resources.avatar_designer_4
import com.skillcircle.resources.avatar_designer_5
import com.skillcircle.resources.avatar_designer_6
import com.skillcircle.resources.avatar_designer_7
import com.skillcircle.resources.avatar_designer_8
import com.skillcircle.resources.avatar_elvin
import com.skillcircle.resources.avatar_group_1
import com.skillcircle.resources.avatar_group_2
import com.skillcircle.resources.avatar_group_3
import com.skillcircle.resources.avatar_james
import com.skillcircle.resources.avatar_jessamine
import com.skillcircle.resources.avatar_marcus
import com.skillcircle.resources.avatar_neha
import com.skillcircle.resources.avatar_olivia
import com.skillcircle.resources.avatar_robbie
import com.skillcircle.resources.avatar_teams_sc
import com.skillcircle.resources.course_ux_designer
import org.jetbrains.compose.resources.DrawableResource

object SeedData {

    val occupations = listOf(
        "Musician",
        "Graphic Designer",
        "UI/UX Designer",
        "Fitness Coach",
        "Dancer",
        "Coder / Software Engineer",
        "Stock Trader",
        "Photographer",
        "Content Creator"
    )

    val communityCategories = listOf(
        "MUSICIAN",
        "GRAPHIC DESIGNER",
        "FITNESS COACH",
        "DANCER",
        "CODER"
    )

    val timingOptions = listOf(
        "9:00 - 11:00 am",
        "11:30 am - 1:30 pm",
        "4:00 - 6:00 pm",
        "6:30 - 8:30 pm",
        "8:30 - 10:00 pm"
    )

    val languageOptions = listOf(
        "English",
        "Hindi",
        "Spanish",
        "French",
        "German",
        "Japanese"
    )

    val presetAvatars: List<Pair<String, DrawableResource>> = listOf(
        "Classic Portrait" to Res.drawable.avatar_robbie,
        "Studio Musician" to Res.drawable.avatar_james,
        "Creative Pro" to Res.drawable.avatar_neha,
        "3D Avatar Peach" to Res.drawable.avatar_3d_bun,
        "3D Avatar Curly" to Res.drawable.avatar_3d_curly,
        "3D Avatar Studio" to Res.drawable.avatar_3d_hijab,
        "3D Avatar Blonde" to Res.drawable.avatar_3d_blonde
    )

    val mentors: List<Mentor> = listOf(
        Mentor(
            id = "james_smith",
            name = "James Smith",
            role = "Musician",
            rating = 4.6f,
            experienceYears = 5,
            likesLabel = "5K+",
            swapsLabel = "60+",
            reviewsCount = 128,
            avatar = Res.drawable.avatar_james,
            phone = "",
            email = "",
            linkedInUrl = "https://www.linkedin.com/feed/",
            description = "I am a highly skilled and passionate musician with over 5 years of experience in the music industry. With a strong background in composing and producing, I have successfully created captivating melodies and arrangements across various genres. My ability to connect with audiences through my music has earned me a solid reputation and a consistent 4.6/5 rating.",
            achievements = listOf(
                "Released two successful albums that garnered positive reviews and substantial airplay",
                "Awarded \"Best Original Soundtrack\" at the XYZ Film Festival for my composition in the film \"Dreamscape\"",
                "Collaborated with renowned artists and musicians, broadening my musical horizons."
            ),
            categoryTags = listOf("Musician", "Producer", "Guitar", "Audio"),
            username = "james_smith"
        ),
        Mentor(
            id = "robbie_harrison",
            name = "Robbie Harrison",
            role = "Musician",
            rating = 4.8f,
            experienceYears = 8,
            likesLabel = "3K+",
            swapsLabel = "65+",
            reviewsCount = 146,
            avatar = Res.drawable.avatar_robbie,
            phone = "",
            email = "",
            linkedInUrl = "https://www.linkedin.com/feed/",
            description = "I am a highly skilled and passionate musician with over 8 years of experience in the music industry. With a strong background in composing and producing, I have successfully created captivating melodies and arrangements across various genres. My ability to connect with audiences through my music has earned me a solid reputation and a consistent 4/5 rating.",
            achievements = listOf(
                "Released two successful albums that garnered positive reviews and substantial airplay",
                "Awarded \"Best Original Soundtrack\" at the XYZ Film Festival for my composition in the film \"Dreamscape\"",
                "Collaborated with renowned artists and musicians, broadening my musical horizons."
            ),
            categoryTags = listOf("Musician", "Acoustic", "Songwriting", "Vocals"),
            username = "robbie_harrison"
        ),
        Mentor(
            id = "elvin_bond",
            name = "Elvin Bond",
            role = "Musician",
            rating = 4.5f,
            experienceYears = 4,
            likesLabel = "4K+",
            swapsLabel = "50+",
            reviewsCount = 151,
            avatar = Res.drawable.avatar_elvin,
            phone = "",
            email = "",
            linkedInUrl = "https://www.linkedin.com/feed/",
            description = "Session guitarist and live sound engineer specializing in fingerstyle acoustic arrangements, music theory coaching, and home studio mixing workflows.",
            achievements = listOf(
                "Performed over 120 live acoustic sets across Europe and North America",
                "Mentored 45+ beginner guitarists in chord progressions and rhythm timing",
                "Published an open-source ear-training progression workbook"
            ),
            categoryTags = listOf("Musician", "Guitar", "Mixing"),
            username = "elvin_bond"
        ),
        Mentor(
            id = "neha_mayumi",
            name = "Neha Mayumi",
            role = "Musician",
            rating = 4.9f,
            experienceYears = 6,
            likesLabel = "7K+",
            swapsLabel = "70+",
            reviewsCount = 228,
            avatar = Res.drawable.avatar_neha,
            phone = "",
            email = "",
            linkedInUrl = "https://www.linkedin.com/feed/",
            description = "Classical pianist and electronic music composer blending orchestral harmony with modern synth production. Always excited to swap piano sessions for UI design or coding skills.",
            achievements = listOf(
                "Featured composer at Indie Sound Showcase 2024",
                "Coached 80+ students in piano sight-reading and Ableton Live",
                "Produced score for 4 award-nominated short documentaries"
            ),
            categoryTags = listOf("Musician", "Piano", "Synth", "Composition"),
            username = "neha_mayumi"
        ),
        Mentor(
            id = "jessamine_mumtaz",
            name = "Jessamine Mumtaz",
            role = "Designer",
            rating = 4.7f,
            experienceYears = 4,
            likesLabel = "258",
            swapsLabel = "23",
            reviewsCount = 19,
            avatar = Res.drawable.avatar_jessamine,
            phone = "",
            email = "",
            linkedInUrl = "https://www.linkedin.com/feed/",
            description = "Product and brand graphic designer crafting cohesive design systems, mobile prototypes, and expressive editorial typography.",
            achievements = listOf(
                "Led UI/UX redesign for 3 consumer mobile apps exceeding 250K downloads",
                "Speaker at Community Design Jam on accessible color contrast",
                "Published 15+ Figma UI kits used across SkillCircle design circles"
            ),
            categoryTags = listOf("Graphic Designer", "Designer", "Figma", "UI/UX"),
            username = "jessamine_mumtaz"
        ),
        Mentor(
            id = "marcus_vance",
            name = "Marcus Vance",
            role = "Stock Trader",
            rating = 4.6f,
            experienceYears = 5,
            likesLabel = "500+",
            swapsLabel = "41",
            reviewsCount = 200,
            avatar = Res.drawable.avatar_marcus,
            phone = "",
            email = "",
            linkedInUrl = "https://www.linkedin.com/feed/",
            description = "Quantitative market analyst and swing-trading educator teaching risk management, portfolio allocation, and financial modeling fundamentals.",
            achievements = listOf(
                "Conducted 60+ peer workshops on portfolio diversification",
                "Built algorithmic backtesting spreadsheets for beginner investors",
                "Top-rated SkillCircle mentor for finance & analytical thinking"
            ),
            categoryTags = listOf("Stock Trader", "Finance", "Coder"),
            username = "marcus_vance"
        ),
        Mentor(
            id = "aria_lin",
            name = "Aria Lin",
            role = "Coder",
            rating = 4.9f,
            experienceYears = 7,
            likesLabel = "6K+",
            swapsLabel = "82+",
            reviewsCount = 194,
            avatar = Res.drawable.avatar_designer_7,
            phone = "",
            email = "",
            linkedInUrl = "https://www.linkedin.com/feed/",
            description = "Mobile software architect passionate about teaching clean app design, modern UI craftsmanship, and responsive user experiences.",
            achievements = listOf(
                "Shipped 6 consumer mobile apps from concept to launch",
                "Mentored 50+ developers in state management and testing",
                "Author of weekly mobile architecture breakdowns"
            ),
            categoryTags = listOf("Coder", "Mobile", "Architecture", "UI/UX"),
            username = "aria_lin"
        ),
        Mentor(
            id = "devon_cross",
            name = "Devon Cross",
            role = "Fitness Coach",
            rating = 4.8f,
            experienceYears = 6,
            likesLabel = "3.4K",
            swapsLabel = "48+",
            reviewsCount = 112,
            avatar = Res.drawable.avatar_designer_6,
            phone = "",
            email = "",
            linkedInUrl = "https://www.linkedin.com/feed/",
            description = "Certified strength & mobility coach helping busy creators and engineers build sustainable posture, core endurance, and home workout routines.",
            achievements = listOf(
                "NASM Certified Personal Trainer with 6 years of coaching",
                "Designed desk-recovery mobility programs for 100+ tech workers",
                "Completed 5 marathons and 2 half-Ironman events"
            ),
            categoryTags = listOf("Fitness Coach", "Mobility", "Strength"),
            username = "devon_cross"
        ),
        Mentor(
            id = "maya_santos",
            name = "Maya Santos",
            role = "Dancer",
            rating = 4.8f,
            experienceYears = 5,
            likesLabel = "4.2K",
            swapsLabel = "54+",
            reviewsCount = 134,
            avatar = Res.drawable.avatar_designer_8,
            phone = "",
            email = "",
            linkedInUrl = "https://www.linkedin.com/feed/",
            description = "Contemporary choreographer and hip-hop instructor teaching rhythm, stage confidence, and expressive movement routines for all skill levels.",
            achievements = listOf(
                "Lead choreographer for Urban Fusion Dance Collective",
                "Taught 200+ beginner-friendly live and virtual dance swaps",
                "Finalist at National Contemporary Movement Showcase"
            ),
            categoryTags = listOf("Dancer", "Choreography", "Rhythm"),
            username = "maya_santos"
        )
    )

    // Offline read-only fallback sample courses (#67). Live content comes from public.courses.
    val courses: List<Course> = listOf(
        Course(
            id = "ux_design_figma",
            title = "Learn UI/UX Design , Figma and Prototyping",
            instructor = "Brad Frost",
            studentsLabel = "21,390 students",
            durationLabel = "10 h 26m",
            thumbnail = Res.drawable.course_ux_designer,
            category = "Design",
            summary = "Master atomic design principles, responsive auto-layout grids, component libraries, and interactive mobile prototyping in Figma from scratch.",
            lessons = listOf(
                "1. Foundations of Atomic Design Systems",
                "2. Wireframing Mobile Flows & Hierarchy",
                "3. Auto-Layout & Reusable Component Variants",
                "4. Micro-Interactions & Clickable Prototypes"
            )
        ),
        Course(
            id = "music_production_basics",
            title = "Acoustic Composition & Studio Mixing Essentials",
            instructor = "Robbie Harrison",
            studentsLabel = "14,820 students",
            durationLabel = "6 h 45m",
            thumbnail = Res.drawable.article_books,
            category = "Music",
            summary = "Learn chord voicings, multi-track acoustic recording, EQ balancing, and mastering tracks for streaming platforms.",
            lessons = listOf(
                "1. Building Emotional Chord Progressions",
                "2. Clean Vocal & Guitar Mic Placement",
                "3. Mixing Depth, Compression & Reverb"
            )
        ),
        Course(
            id = "kmp_mobile_craft",
            title = "Modern Mobile UI Architecture & Craft",
            instructor = "Aria Lin",
            studentsLabel = "11,540 students",
            durationLabel = "8 h 15m",
            thumbnail = Res.drawable.article_internships,
            category = "Coding",
            summary = "Design responsive mobile interfaces, clean state management flows, and intuitive gesture interactions step by step.",
            lessons = listOf(
                "1. Scalable Mobile App Architecture",
                "2. Adaptive Layouts & Touch Gestures",
                "3. Packaging, Polishing & Shipping"
            )
        )
    )

    // Offline read-only fallback sample articles (#67). Live content comes from public.articles.
    val articles: List<ExploreArticle> = listOf(
        ExploreArticle(
            id = "skill_swap_guide",
            title = "How to Run a Great First Skill Swap",
            excerpt = "Set clear goals, trade real feedback, and keep weekly sessions balanced with time credits.",
            fullBody = "SkillCircle is built around hands-on peer exchange. Before your first session, write down one concrete outcome you want to learn and one mini-project you can review together.\n\nKeep the first 10 minutes for alignment, spend 35 minutes practicing live, and reserve the final 10 minutes to agree on a small follow-up exercise. After both sides confirm completion, your rating and review help the whole circle find dependable partners.",
            authorName = "SkillCircle Editorial",
            authorAvatar = null,
            coverImage = Res.drawable.article_books,
            isFeatured = true,
            coverKey = "article_books",
            isPublished = true
        ),
        ExploreArticle(
            id = "internships_platform",
            title = "Internships & Portfolio Readiness",
            excerpt = "Pair academic or internship applications with peer portfolio reviews and mock interviews on SkillCircle.",
            fullBody = "Undergraduate, postgraduate, and early-career learners can turn strong peer feedback into standout applications. Swap portfolio critiques, resume reviews, and mock interviews with mentors who already work in your target field.\n\nBookmark learning guides in Explore to track your lesson progress while you schedule practical 1-on-1 swaps.",
            authorName = "SkillCircle Editorial",
            authorAvatar = null,
            coverImage = Res.drawable.article_internships,
            isFeatured = false,
            coverKey = "article_internships",
            isPublished = true
        )
    )

    val communities: List<CommunityGroup> = listOf(
        CommunityGroup(
            id = "graphic_era",
            name = "Graphic Era",
            category = "GRAPHIC DESIGNER",
            description = "Unleash your creativity and join our vibrant community of graphic designers, where ideas ignite and talents flourish",
            memberCountLabel = "80+",
            badgeCountLabel = "50+",
            memberAvatars = listOf(Res.drawable.avatar_group_1, Res.drawable.avatar_designer_2, Res.drawable.avatar_designer_5)
        ),
        CommunityGroup(
            id = "design_connect",
            name = "DesignConnect",
            category = "GRAPHIC DESIGNER",
            description = "Unleash your artistic genius within a thriving community of graphic designers, where inspiration flows and collaborations thrive",
            memberCountLabel = "120+",
            badgeCountLabel = null,
            memberAvatars = listOf(Res.drawable.avatar_designer_1, Res.drawable.avatar_designer_7, Res.drawable.avatar_designer_4)
        ),
        CommunityGroup(
            id = "pixel_pulse",
            name = "PixelPulse",
            category = "GRAPHIC DESIGNER",
            description = "Unleash your artistic genius within a thriving community of graphic designers, where inspiration flows and collaborations thrive",
            memberCountLabel = "95+",
            badgeCountLabel = "50+",
            memberAvatars = listOf(Res.drawable.avatar_designer_3, Res.drawable.avatar_designer_6, Res.drawable.avatar_designer_2)
        ),
        CommunityGroup(
            id = "chord_craft",
            name = "ChordCraft Circle",
            category = "MUSICIAN",
            description = "Connect with session musicians, songwriters, and audio producers to trade arrangement feedback and live jam sessions",
            memberCountLabel = "140+",
            badgeCountLabel = "80+",
            memberAvatars = listOf(Res.drawable.avatar_robbie, Res.drawable.avatar_james, Res.drawable.avatar_neha)
        ),
        CommunityGroup(
            id = "sound_forge",
            name = "SoundForge",
            category = "MUSICIAN",
            description = "Weekly melody swaps, vocal production critiques, and collaborative acoustic recordings across genres",
            memberCountLabel = "65+",
            badgeCountLabel = null,
            memberAvatars = listOf(Res.drawable.avatar_elvin, Res.drawable.avatar_group_3, Res.drawable.avatar_robbie)
        ),
        CommunityGroup(
            id = "core_vibe",
            name = "CoreVibe Athletics",
            category = "FITNESS COACH",
            description = "Swap personalized mobility routines, strength programming, and mindful recovery habits with certified coaches",
            memberCountLabel = "70+",
            badgeCountLabel = "40+",
            memberAvatars = listOf(Res.drawable.avatar_designer_6, Res.drawable.avatar_group_1, Res.drawable.avatar_group_2)
        ),
        CommunityGroup(
            id = "rhythm_pulse",
            name = "RhythmPulse Studio",
            category = "DANCER",
            description = "Share choreography breakdowns, footwork drills, and rhythm workshops in an encouraging peer studio",
            memberCountLabel = "90+",
            badgeCountLabel = "50+",
            memberAvatars = listOf(Res.drawable.avatar_designer_8, Res.drawable.avatar_designer_5, Res.drawable.avatar_group_3)
        ),
        CommunityGroup(
            id = "kotlin_guild",
            name = "CodeCraft Guild",
            category = "CODER",
            description = "Trade mobile UI craft, backend APIs, system design, and code review sessions with fellow builders",
            memberCountLabel = "210+",
            badgeCountLabel = "99+",
            memberAvatars = listOf(Res.drawable.avatar_designer_7, Res.drawable.avatar_marcus, Res.drawable.avatar_designer_1)
        )
    )

    val initialSwaps: List<SwapEntry> = listOf(
        SwapEntry(
            id = "swap_send_robbie",
            mentorId = "robbie_harrison",
            isSentByMe = true,
            status = SwapStatus.ACCEPTED
        ),
        SwapEntry(
            id = "swap_send_james",
            mentorId = "james_smith",
            isSentByMe = true,
            status = SwapStatus.DECLINED
        ),
        SwapEntry(
            id = "swap_recv_robbie",
            mentorId = "robbie_harrison",
            isSentByMe = false,
            status = SwapStatus.SEEN
        ),
        SwapEntry(
            id = "swap_recv_jessamine",
            mentorId = "jessamine_mumtaz",
            isSentByMe = false,
            status = SwapStatus.PENDING
        ),
        SwapEntry(
            id = "swap_recv_marcus",
            mentorId = "marcus_vance",
            isSentByMe = false,
            status = SwapStatus.PENDING
        )
    )

    val initialThreads: List<ChatThread> = listOf(
        ChatThread(
            id = "thread_robbie",
            mentorId = "robbie_harrison",
            title = "Robbie Harrison",
            subtitlePreview = "Hey there! We're thrilled to have you join ...",
            timeLabel = "12:05",
            avatar = Res.drawable.avatar_robbie,
            isOnline = true,
            hasUnread = true,
            messages = listOf(
                ChatMessage(
                    id = "m_welcome",
                    senderIsMe = false,
                    text = "Welcome to SkillCircle! Hey there! We're thrilled to have you join our vibrant community of skill enthusiasts and learners. SkillCircle is your go-to platform for unleashing your potential and connecting with others who are eager to share their expertise.\n\nWith SkillCircle, you have the unique opportunity to learn new skills while also sharing your own knowledge. Whether you're a master pianist looking to learn pottery or a budding photographer seeking coding lessons, we've got you covered!\n\nOur platform is all about personalized learning experiences. You can customize your classes based on your preferences, learning style, and schedule. Want to learn guitar in the evenings? Or perhaps you'd like to dive into graphic design during your lunch break? We've got instructors who can match your needs and availability.\n\nSo, what are you waiting for? Discover a world of limitless possibilities and embark on your skill-swapping journey with SkillCircle. Connect with like-minded individuals, expand your skillset, and foster meaningful connections along the way.\n\nRemember, the more you engage, the more you gain. Embrace the power of skills and let SkillCircle be your guiding light. Get ready to swap, share, and soar to new heights!\n\nHappy SkillSwapping,\nThe SkillCircle Team",
                    timestamp = "12:00",
                    isWelcomeBanner = true
                ),
                ChatMessage(
                    id = "m_robbie_hi",
                    senderIsMe = false,
                    text = "Hi",
                    timestamp = "12:04"
                ),
                ChatMessage(
                    id = "m_schedule_invite",
                    senderIsMe = true,
                    text = "Let's find a mutually convenient time to schedule our class and make the most of our shared skills!",
                    timestamp = "12:05",
                    scheduleInviteState = ScheduleInviteState.PENDING_TAP
                )
            )
        ),
        ChatThread(
            id = "thread_teams_sc",
            mentorId = null,
            title = "Teams of SC",
            subtitlePreview = "Hey there! We're thrilled to have you join ...",
            timeLabel = "12:01",
            avatar = Res.drawable.avatar_teams_sc,
            isOnline = true,
            hasUnread = true,
            messages = listOf(
                ChatMessage(
                    id = "m_sc_welcome",
                    senderIsMe = false,
                    text = "Welcome to SkillCircle! Tap any mentor profile to send a swap request, join communities matching your craft, or schedule your upcoming skill-sharing sessions directly inside the Time Table.",
                    timestamp = "12:01",
                    isWelcomeBanner = true
                )
            )
        )
    )

    val initialScheduledClasses: List<ScheduledClass> = listOf(
        ScheduledClass(
            id = "class_1",
            monthName = "July",
            dayOfMonth = 1,
            year = 2023,
            timingLabel = "4:00 - 6:00 pm",
            totalDays = 30,
            gapDays = 1,
            note = "Kindly consider accepting the proposed time for the class, as it aligns with my availability and would be convenient for both of us.",
            partnerName = "Robbie Harrison",
            topic = "Acoustic Composition & Songwriting Swap"
        ),
        ScheduledClass(
            id = "class_2",
            monthName = "July",
            dayOfMonth = 31,
            year = 2023,
            timingLabel = "4:00 - 6:00 pm",
            totalDays = 30,
            gapDays = 1,
            note = "Follow-up melody & arrangement workshop.",
            partnerName = "Robbie Harrison",
            topic = "Chord Voicing & Production Critique"
        )
    )

    val initialHistory: List<HistoryItem> = listOf(
        HistoryItem(
            id = "hist_1",
            title = "Swap Accepted with Robbie Harrison",
            subtitle = "Musician • 8year+ experience",
            dateLabel = "Today, 12:05 PM",
            statusLabel = "Active"
        ),
        HistoryItem(
            id = "hist_2",
            title = "Completed Lesson: UI/UX & Figma Basics",
            subtitle = "Brad Frost • Free Learning",
            dateLabel = "Yesterday",
            statusLabel = "Completed"
        ),
        HistoryItem(
            id = "hist_3",
            title = "Swap Request Sent to James Smith",
            subtitle = "Musician • Acoustic & Composition",
            dateLabel = "2 days ago",
            statusLabel = "Seen"
        )
    )

    val exploreCategories = listOf(
        "All",
        "Music",
        "Coding",
        "Design",
        "Languages",
        "Cooking",
        "Fitness",
        "Dance"
    )

    val skillLevels = listOf("Beginner", "Intermediate", "Advanced")

    val quickLearnChips = listOf("Guitar", "Cooking", "Photography", "Kannada", "Python", "UI/UX")

    val defaultSkillTaxonomy: List<SkillTaxonomyRow> = listOf(
        SkillTaxonomyRow("guitar", "Guitar", "Music"),
        SkillTaxonomyRow("piano", "Piano", "Music"),
        SkillTaxonomyRow("vocals", "Vocals", "Music"),
        SkillTaxonomyRow("songwriting", "Songwriting", "Music"),
        SkillTaxonomyRow("audio_production", "Audio Production", "Music"),
        SkillTaxonomyRow("drums", "Drums", "Music"),
        SkillTaxonomyRow("python", "Python Basics", "Coding"),
        SkillTaxonomyRow("mobile_ui", "Mobile UI", "Coding"),
        SkillTaxonomyRow("web_dev", "Web Development", "Coding"),
        SkillTaxonomyRow("kotlin", "Kotlin", "Coding"),
        SkillTaxonomyRow("javascript", "JavaScript", "Coding"),
        SkillTaxonomyRow("swift", "Swift", "Coding"),
        SkillTaxonomyRow("rust", "Rust", "Coding"),
        SkillTaxonomyRow("sql", "SQL", "Coding"),
        SkillTaxonomyRow("data_science", "Data Science", "Coding"),
        SkillTaxonomyRow("figma", "Figma", "Design"),
        SkillTaxonomyRow("ui_ux", "UI/UX Design", "Design"),
        SkillTaxonomyRow("graphic_design", "Graphic Design", "Design"),
        SkillTaxonomyRow("illustration", "Illustration", "Design"),
        SkillTaxonomyRow("branding", "Branding", "Design"),
        SkillTaxonomyRow("photography", "Photography", "Creative"),
        SkillTaxonomyRow("video_editing", "Video Editing", "Creative"),
        SkillTaxonomyRow("chess", "Chess", "Creative"),
        SkillTaxonomyRow("writing", "Creative Writing", "Creative"),
        SkillTaxonomyRow("public_speaking", "Public Speaking", "Communication"),
        SkillTaxonomyRow("english", "Spoken English", "Languages"),
        SkillTaxonomyRow("hindi", "Hindi", "Languages"),
        SkillTaxonomyRow("kannada", "Kannada", "Languages"),
        SkillTaxonomyRow("spanish", "Spanish", "Languages"),
        SkillTaxonomyRow("french", "French", "Languages"),
        SkillTaxonomyRow("german", "German", "Languages"),
        SkillTaxonomyRow("japanese", "Japanese", "Languages"),
        SkillTaxonomyRow("cooking", "Home Cooking", "Cooking"),
        SkillTaxonomyRow("baking", "Baking", "Cooking"),
        SkillTaxonomyRow("south_indian_cooking", "South Indian Cooking", "Cooking"),
        SkillTaxonomyRow("yoga", "Yoga & Mobility", "Fitness"),
        SkillTaxonomyRow("strength_training", "Strength Training", "Fitness"),
        SkillTaxonomyRow("running", "Running", "Fitness"),
        SkillTaxonomyRow("pilates", "Pilates", "Fitness"),
        SkillTaxonomyRow("salsa", "Salsa", "Dance"),
        SkillTaxonomyRow("hip_hop_dance", "Hip Hop Dance", "Dance"),
        SkillTaxonomyRow("contemporary_dance", "Contemporary Dance", "Dance"),
        SkillTaxonomyRow("finance", "Personal Finance", "Finance")
    )

    val quickRateTags = listOf("Patient", "Clear", "On time", "Friendly")

    val defaultWorkshops = listOf(
        WorkshopItem(
            id = "ws_photography",
            title = "Basics of Photography",
            host = "by Karthik Hegde",
            dateTime = "Sat, 28 Nov · 11:00 am",
            location = "In person · Tilakwadi",
            filledSeats = 12,
            totalSeats = 20,
            toneIndex = 0
        ),
        WorkshopItem(
            id = "ws_english",
            title = "Spoken English Circle",
            host = "by Priya Desai",
            dateTime = "Sun, 29 Nov · 6:00 pm",
            location = "Online",
            filledSeats = 8,
            totalSeats = 15,
            toneIndex = 1
        ),
        WorkshopItem(
            id = "ws_cooking",
            title = "Home Cooking: South Indian",
            host = "by Lakshmi Rao",
            dateTime = "Wed, 2 Dec · 5:00 pm",
            location = "In person · Shahapur",
            filledSeats = 5,
            totalSeats = 10,
            toneIndex = 2
        )
    )

    val adminMonthlyClasses = listOf(38, 46, 44, 62, 55, 76, 68, 84, 92, 98, 108, 124)
}
