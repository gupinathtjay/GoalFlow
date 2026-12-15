package com.example.model

import com.example.domain.CalendarMath

object StarterGoals {

    val GUITAR_PRACTICE_TAGS = listOf(
        "Chord practice",
        "Strumming",
        "Finger exercises",
        "Song practice",
        "Music theory"
    )

    fun create13StarterGoals(userId: String, startDate: String): List<Goal> = listOf(
        Goal(
            id = "starter_01_gym",
            userId = userId,
            title = "Gym / Physical Fitness",
            description = "Strength, cardio, and mobility training to stay energized and healthy.",
            category = "Health & Fitness",
            iconName = "fitness",
            colorHex = "#16A34A",
            kind = GoalKind.HABIT.name,
            trackingType = TrackingType.BOOLEAN.name,
            dailyTarget = 1.0,
            weeklyTarget = 5.0,
            monthlyTarget = 22.0,
            unit = "session",
            priority = GoalPriority.HIGH.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6),
            sortOrder = 0,
            startDate = startDate,
            starterKey = "gym_fitness"
        ),
        Goal(
            id = "starter_02_study",
            userId = userId,
            title = "Study / University",
            description = "Focused academic coursework, lecture review, and assignments.",
            category = "Education",
            iconName = "school",
            colorHex = "#2563EB",
            kind = GoalKind.GOAL.name,
            trackingType = TrackingType.DURATION.name,
            dailyTarget = 90.0,
            weeklyTarget = 540.0,
            monthlyTarget = 2400.0,
            unit = "minutes",
            priority = GoalPriority.HIGH.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6),
            sortOrder = 1,
            startDate = startDate,
            starterKey = "study_university"
        ),
        Goal(
            id = "starter_03_reading",
            userId = userId,
            title = "Daily 30 Minutes Reading",
            description = "Read non-fiction, engineering books, or literature every day.",
            category = "Growth",
            iconName = "menu_book",
            colorHex = "#7C3AED",
            kind = GoalKind.HABIT.name,
            trackingType = TrackingType.DURATION.name,
            dailyTarget = 30.0,
            weeklyTarget = 210.0,
            monthlyTarget = 900.0,
            unit = "minutes",
            priority = GoalPriority.MEDIUM.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6, 7),
            sortOrder = 2,
            startDate = startDate,
            starterKey = "daily_reading"
        ),
        Goal(
            id = "starter_04_english",
            userId = userId,
            title = "English Speaking Practice",
            description = "Practice fluent articulation, pronunciation, and active speaking.",
            category = "Communication",
            iconName = "record_voice_over",
            colorHex = "#0891B2",
            kind = GoalKind.HABIT.name,
            trackingType = TrackingType.DURATION.name,
            dailyTarget = 20.0,
            weeklyTarget = 140.0,
            monthlyTarget = 600.0,
            unit = "minutes",
            priority = GoalPriority.MEDIUM.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6, 7),
            sortOrder = 3,
            startDate = startDate,
            starterKey = "english_speaking"
        ),
        Goal(
            id = "starter_05_cp",
            userId = userId,
            title = "Competitive Programming",
            description = "Solve algorithmic challenges and sharpen data structures mastery.",
            category = "Engineering",
            iconName = "code",
            colorHex = "#EA580C",
            kind = GoalKind.GOAL.name,
            trackingType = TrackingType.QUANTITY.name,
            dailyTarget = 2.0,
            weeklyTarget = 14.0,
            monthlyTarget = 60.0,
            unit = "problems",
            priority = GoalPriority.HIGH.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6),
            sortOrder = 4,
            startDate = startDate,
            starterKey = "competitive_programming"
        ),
        Goal(
            id = "starter_06_webdev",
            userId = userId,
            title = "Learn Web Development",
            description = "Build modern frontend & backend skills through hands-on modules.",
            category = "Engineering",
            iconName = "language",
            colorHex = "#3B82F6",
            kind = GoalKind.GOAL.name,
            trackingType = TrackingType.DURATION.name,
            dailyTarget = 45.0,
            weeklyTarget = 270.0,
            monthlyTarget = 1200.0,
            unit = "minutes",
            priority = GoalPriority.HIGH.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6),
            sortOrder = 5,
            startDate = startDate,
            starterKey = "web_development"
        ),
        Goal(
            id = "starter_07_wake_early",
            userId = userId,
            title = "Wake Up Early",
            description = "Start the day before 6:30 AM with clear morning intention.",
            category = "Discipline",
            iconName = "wb_sunny",
            colorHex = "#F59E0B",
            kind = GoalKind.HABIT.name,
            trackingType = TrackingType.BOOLEAN.name,
            dailyTarget = 1.0,
            weeklyTarget = 7.0,
            monthlyTarget = 30.0,
            unit = "morning",
            priority = GoalPriority.MEDIUM.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6, 7),
            sortOrder = 6,
            startDate = startDate,
            starterKey = "wake_up_early"
        ),
        Goal(
            id = "starter_08_meditation",
            userId = userId,
            title = "Meditation / Prayer",
            description = "Daily mindfulness, gratitude, and quiet spiritual reflection.",
            category = "Mindfulness",
            iconName = "self_improvement",
            colorHex = "#10B981",
            kind = GoalKind.HABIT.name,
            trackingType = TrackingType.DURATION.name,
            dailyTarget = 15.0,
            weeklyTarget = 105.0,
            monthlyTarget = 450.0,
            unit = "minutes",
            priority = GoalPriority.MEDIUM.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6, 7),
            sortOrder = 7,
            startDate = startDate,
            starterKey = "meditation_prayer"
        ),
        Goal(
            id = "starter_09_social_media",
            userId = userId,
            title = "No Unnecessary Social Media",
            description = "Protect deep focus by avoiding mindless social media scrolling.",
            category = "Discipline",
            iconName = "do_not_disturb_on",
            colorHex = "#EF4444",
            kind = GoalKind.HABIT.name,
            trackingType = TrackingType.BOOLEAN.name,
            dailyTarget = 1.0,
            weeklyTarget = 7.0,
            monthlyTarget = 30.0,
            unit = "focus day",
            priority = GoalPriority.MEDIUM.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6, 7),
            sortOrder = 8,
            startDate = startDate,
            starterKey = "no_social_media"
        ),
        Goal(
            id = "starter_10_projects",
            userId = userId,
            title = "Personal Project Development",
            description = "Ship meaningful personal software features and portfolio projects.",
            category = "Engineering",
            iconName = "rocket_launch",
            colorHex = "#6366F1",
            kind = GoalKind.GOAL.name,
            trackingType = TrackingType.DURATION.name,
            dailyTarget = 45.0,
            weeklyTarget = 270.0,
            monthlyTarget = 1200.0,
            unit = "minutes",
            priority = GoalPriority.HIGH.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6),
            sortOrder = 9,
            startDate = startDate,
            starterKey = "personal_projects"
        ),
        Goal(
            id = "starter_11_finance",
            userId = userId,
            title = "Financial Discipline",
            description = "Log expenses, stick to daily budget, and eliminate impulse spending.",
            category = "Finance",
            iconName = "savings",
            colorHex = "#0D9488",
            kind = GoalKind.HABIT.name,
            trackingType = TrackingType.BOOLEAN.name,
            dailyTarget = 1.0,
            weeklyTarget = 7.0,
            monthlyTarget = 30.0,
            unit = "check-in",
            priority = GoalPriority.MEDIUM.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6, 7),
            sortOrder = 10,
            startDate = startDate,
            starterKey = "financial_discipline"
        ),
        Goal(
            id = "starter_12_community",
            userId = userId,
            title = "Help Others / Community Service",
            description = "Mentor peers, contribute positively, or support community initiatives.",
            category = "Community",
            iconName = "volunteer_activism",
            colorHex = "#EC4899",
            kind = GoalKind.HABIT.name,
            trackingType = TrackingType.QUANTITY.name,
            dailyTarget = 1.0,
            weeklyTarget = 5.0,
            monthlyTarget = 20.0,
            unit = "acts",
            priority = GoalPriority.LOW.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6, 7),
            sortOrder = 11,
            startDate = startDate,
            starterKey = "community_service"
        ),
        Goal(
            id = "starter_13_guitar",
            userId = userId,
            title = "Guitar Practice – 30 Minutes Daily",
            description = "Daily guitar mastery: chords, strumming, fingerstyle, songs, and theory.",
            category = "Music",
            iconName = "music_note",
            colorHex = "#D97706",
            kind = GoalKind.HABIT.name,
            trackingType = TrackingType.DURATION.name,
            dailyTarget = 30.0,
            weeklyTarget = 210.0,
            monthlyTarget = 900.0,
            unit = "minutes",
            priority = GoalPriority.HIGH.name,
            status = GoalStatus.ACTIVE.name,
            scheduledDays = listOf(1, 2, 3, 4, 5, 6, 7),
            sortOrder = 12,
            startDate = startDate,
            starterKey = "guitar_practice"
        )
    )

    fun createDefaultReminders(userId: String): List<ReminderItem> = listOf(
        ReminderItem(
            id = "rem_wake_early",
            userId = userId,
            title = "Wake Up Early",
            message = "Start strong! Log your morning wake-up and mindfulness.",
            goalId = "starter_07_wake_early",
            hour = 6,
            minute = 15,
            daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
            enabled = false
        ),
        ReminderItem(
            id = "rem_study",
            userId = userId,
            title = "Study & Coding Focus",
            message = "Time for deep work on University study and programming.",
            goalId = "starter_02_study",
            hour = 10,
            minute = 0,
            daysOfWeek = listOf(1, 2, 3, 4, 5, 6),
            enabled = false
        ),
        ReminderItem(
            id = "rem_guitar",
            userId = userId,
            title = "Guitar Practice (30 min)",
            message = "Pick up your guitar for your 30-minute daily session!",
            goalId = "starter_13_guitar",
            hour = 18,
            minute = 30,
            daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
            enabled = false
        ),
        ReminderItem(
            id = "rem_reading",
            userId = userId,
            title = "Daily 30m Reading",
            message = "Wind down with 30 minutes of focused reading.",
            goalId = "starter_03_reading",
            hour = 21,
            minute = 0,
            daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7),
            enabled = false
        )
    )

    fun generateDemoRecords(goals: List<Goal>, today: String): List<DailyRecord> {
        val records = mutableListOf<DailyRecord>()
        val tagOptions = GUITAR_PRACTICE_TAGS
        for (daysAgo in 1..40) {
            val date = CalendarMath.addDays(today, -daysAgo)
            val dow = CalendarMath.isoDayOfWeek(date)
            val isPerfectDaySeed = daysAgo in listOf(1, 2, 3, 6, 7, 10, 14, 15, 20, 21, 28)
            val isRestLikeDay = daysAgo in listOf(12, 25, 34)
            if (isRestLikeDay) continue

            goals.forEachIndexed { idx, goal ->
                if (!goal.scheduledDays.contains(dow)) return@forEachIndexed
                val hitTarget = isPerfectDaySeed || ((daysAgo + idx) % 4 != 0)
                val tracking = goal.resolvedTrackingType()
                val target = goal.dailyTarget
                val actual = when {
                    goal.isGuitarGoal() -> when {
                        daysAgo % 7 == 0 -> 45.0
                        hitTarget -> 30.0 + ((daysAgo * 3) % 14)
                        else -> 18.0
                    }
                    tracking == TrackingType.BOOLEAN -> if (hitTarget) 1.0 else 0.0
                    tracking == TrackingType.DURATION -> if (hitTarget) target else (target * 0.65).toInt().toDouble()
                    tracking == TrackingType.QUANTITY -> if (hitTarget) target else (target - 1.0).coerceAtLeast(0.0)
                    else -> if (hitTarget) target else target * 0.5
                }
                val completed = actual >= target && target > 0.0
                if (actual > 0.0 || hitTarget) {
                    val tags = if (goal.isGuitarGoal()) {
                        listOf(tagOptions[daysAgo % tagOptions.size], tagOptions[(daysAgo + 2) % tagOptions.size]).distinct()
                    } else emptyList()
                    val note = if (goal.isGuitarGoal()) {
                        "Session ${tags.joinToString(" & ")} (${actual.toInt()}m)"
                    } else ""
                    records.add(
                        DailyRecord(
                            id = "${date}_${goal.id}",
                            userId = "demo",
                            date = date,
                            goalId = goal.id,
                            goalTitleSnapshot = goal.title,
                            trackingType = goal.trackingType,
                            targetValue = target,
                            actualValue = actual,
                            completed = completed,
                            notes = note,
                            practiceTags = tags
                        )
                    )
                }
            }
        }
        // Seed partial progress today so user can experience completing Guitar & habits live
        val reading = goals.firstOrNull { it.starterKey == "daily_reading" }
        if (reading != null) {
            records.add(
                DailyRecord(
                    id = "${today}_${reading.id}",
                    userId = "demo",
                    date = today,
                    goalId = reading.id,
                    goalTitleSnapshot = reading.title,
                    trackingType = reading.trackingType,
                    targetValue = reading.dailyTarget,
                    actualValue = 20.0,
                    completed = false,
                    notes = "Reading chapter on system architecture"
                )
            )
        }
        val guitar = goals.firstOrNull { it.isGuitarGoal() }
        if (guitar != null) {
            records.add(
                DailyRecord(
                    id = "${today}_${guitar.id}",
                    userId = "demo",
                    date = today,
                    goalId = guitar.id,
                    goalTitleSnapshot = guitar.title,
                    trackingType = guitar.trackingType,
                    targetValue = 30.0,
                    actualValue = 15.0,
                    completed = false,
                    notes = "Warmup finger exercises",
                    practiceTags = listOf("Finger exercises")
                )
            )
        }
        val wakeEarly = goals.firstOrNull { it.starterKey == "wake_up_early" }
        if (wakeEarly != null) {
            records.add(
                DailyRecord(
                    id = "${today}_${wakeEarly.id}",
                    userId = "demo",
                    date = today,
                    goalId = wakeEarly.id,
                    goalTitleSnapshot = wakeEarly.title,
                    trackingType = wakeEarly.trackingType,
                    targetValue = 1.0,
                    actualValue = 1.0,
                    completed = true
                )
            )
        }
        return records
    }

    fun generateDemoTasks(today: String): List<TaskItem> = listOf(
        TaskItem(
            id = "demo_task_1",
            userId = "demo",
            title = "Complete Web Architecture Module 4",
            description = "Finish hands-on API integration lab and deploy notes",
            dueDate = today,
            priority = GoalPriority.HIGH.name,
            goalId = "starter_06_webdev",
            completed = false
        ),
        TaskItem(
            id = "demo_task_2",
            userId = "demo",
            title = "Solve 2 Graph BFS/DFS Problems",
            description = "Practice shortest path variations with clean complexity analysis",
            dueDate = today,
            priority = GoalPriority.MEDIUM.name,
            goalId = "starter_05_cp",
            completed = true
        ),
        TaskItem(
            id = "demo_task_3",
            userId = "demo",
            title = "Review Monthly Budget & Savings Transfer",
            description = "Reconcile recurring subscriptions and automate savings",
            dueDate = CalendarMath.addDays(today, 2),
            priority = GoalPriority.MEDIUM.name,
            goalId = "starter_11_finance",
            completed = false
        ),
        TaskItem(
            id = "demo_task_4",
            userId = "demo",
            title = "Submit University Lab Report Draft",
            description = "Proofread citations and upload PDF before deadline",
            dueDate = CalendarMath.addDays(today, -1),
            priority = GoalPriority.HIGH.name,
            goalId = "starter_02_study",
            completed = false
        )
    )

    fun createStarterActivityCategories(userId: String, startDate: String): List<ActivityCategory> = listOf(
        ActivityCategory(
            id = "cat_study",
            userId = userId,
            name = "Study",
            description = "Deep academic, computer science, and engineering practice sessions.",
            iconName = "school",
            colorHex = "#2563EB",
            dailyTargetSeconds = 5400, // 90m
            weeklyTargetSeconds = 32400,
            monthlyTargetSeconds = 144000,
            startDate = startDate,
            sortOrder = 0,
            status = CategoryStatus.ACTIVE.name,
            linkedGoalId = "starter_02_study",
            starterKey = "study"
        ),
        ActivityCategory(
            id = "cat_guitar",
            userId = userId,
            name = "Guitar",
            description = "Focused instrument mastery, technique drills, repertoire, and theory.",
            iconName = "music_note",
            colorHex = "#D97706",
            dailyTargetSeconds = 1800, // 30m
            weeklyTargetSeconds = 12600,
            monthlyTargetSeconds = 54000,
            startDate = startDate,
            sortOrder = 1,
            status = CategoryStatus.ACTIVE.name,
            linkedGoalId = "starter_13_guitar",
            starterKey = "guitar"
        ),
        ActivityCategory(
            id = "cat_reading",
            userId = userId,
            name = "Reading",
            description = "Books, technical literature, spiritual wisdom, and news reading.",
            iconName = "menu_book",
            colorHex = "#7C3AED",
            dailyTargetSeconds = 1800, // 30m
            weeklyTargetSeconds = 12600,
            monthlyTargetSeconds = 54000,
            startDate = startDate,
            sortOrder = 2,
            status = CategoryStatus.ACTIVE.name,
            linkedGoalId = "starter_03_reading",
            starterKey = "reading"
        ),
        ActivityCategory(
            id = "cat_writing",
            userId = userId,
            name = "Writing",
            description = "Journaling, engineering documentation, essays, and research drafts.",
            iconName = "edit_note",
            colorHex = "#0D9488",
            dailyTargetSeconds = 1200, // 20m
            weeklyTargetSeconds = 8400,
            monthlyTargetSeconds = 36000,
            startDate = startDate,
            sortOrder = 3,
            status = CategoryStatus.ACTIVE.name,
            linkedGoalId = null,
            starterKey = "writing"
        )
    )

    fun createStarterSubActivities(userId: String): List<SubActivity> {
        val studySubs = listOf(
            "University Study" to 2400,
            "Competitive Programming" to 2400,
            "Web Development" to 2700,
            "Database Management" to 1800,
            "Operating Systems" to 1800,
            "Mathematics" to 1800,
            "Research Work" to 2400
        ).mapIndexed { idx, (name, targetSec) ->
            SubActivity(
                id = "sub_study_${idx + 1}",
                userId = userId,
                categoryId = "cat_study",
                name = name,
                iconName = "school",
                colorHex = "#2563EB",
                targetSeconds = targetSec,
                sortOrder = idx
            )
        }

        val guitarSubs = listOf(
            "Chord Practice" to 600,
            "Strumming Practice" to 600,
            "Finger Exercises" to 600,
            "Song Practice" to 900,
            "Music Theory" to 600
        ).mapIndexed { idx, (name, targetSec) ->
            SubActivity(
                id = "sub_guitar_${idx + 1}",
                userId = userId,
                categoryId = "cat_guitar",
                name = name,
                iconName = "music_note",
                colorHex = "#D97706",
                targetSeconds = targetSec,
                sortOrder = idx
            )
        }

        val readingSubs = listOf(
            "Bhagavad Gita" to 900,
            "Technical Books" to 1200,
            "Personal Development" to 900,
            "Newspaper" to 600
        ).mapIndexed { idx, (name, targetSec) ->
            SubActivity(
                id = "sub_reading_${idx + 1}",
                userId = userId,
                categoryId = "cat_reading",
                name = name,
                iconName = "menu_book",
                colorHex = "#7C3AED",
                targetSeconds = targetSec,
                sortOrder = idx
            )
        }

        val writingSubs = listOf(
            "Daily Journal" to 600,
            "Technical Documentation" to 1200,
            "Blog Writing" to 1200,
            "Research Writing" to 1200
        ).mapIndexed { idx, (name, targetSec) ->
            SubActivity(
                id = "sub_writing_${idx + 1}",
                userId = userId,
                categoryId = "cat_writing",
                name = name,
                iconName = "edit_note",
                colorHex = "#0D9488",
                targetSeconds = targetSec,
                sortOrder = idx
            )
        }

        return studySubs + guitarSubs + readingSubs + writingSubs
    }

    fun generateDemoActivitySessions(
        today: String,
        categories: List<ActivityCategory>,
        subActivities: List<SubActivity>
    ): List<ActivitySession> {
        val subsByCat = subActivities.groupBy { it.categoryId }
        val result = mutableListOf<ActivitySession>()
        val nowBase = System.currentTimeMillis()
        for (daysAgo in 1..28) {
            if (daysAgo in listOf(5, 12, 25)) continue
            val date = CalendarMath.addDays(today, -daysAgo)
            val dayOffsetMs = daysAgo * 86_400_000L
            categories.forEachIndexed { catIdx, cat ->
                if ((daysAgo + catIdx) % 3 == 2) return@forEachIndexed
                val catSubs = subsByCat[cat.id].orEmpty()
                val chosenSub = catSubs.getOrNull((daysAgo + catIdx) % catSubs.size.coerceAtLeast(1))
                val actualSec = when (cat.id) {
                    "cat_study" -> 2400 + ((daysAgo % 3) * 900)
                    "cat_guitar" -> 1200 + ((daysAgo % 4) * 450)
                    "cat_reading" -> 1200 + ((daysAgo % 2) * 600)
                    else -> 900 + ((daysAgo % 3) * 300)
                }
                val startMs = nowBase - dayOffsetMs - (catIdx * 3_600_000L) - (actualSec * 1000L)
                val endMs = startMs + (actualSec * 1000L)
                result.add(
                    ActivitySession(
                        id = "demo_sess_${date}_${cat.id}",
                        userId = "demo",
                        date = date,
                        categoryId = cat.id,
                        categoryNameSnapshot = cat.name,
                        subActivityId = chosenSub?.id,
                        subActivityNameSnapshot = chosenSub?.name,
                        startMillis = startMs,
                        endMillis = endMs,
                        actualSeconds = actualSec,
                        targetSeconds = cat.dailyTargetSeconds,
                        notes = chosenSub?.let { "Focused on ${it.name}" } ?: "${cat.name} session",
                        status = TimerSessionState.COMPLETED.name,
                        manualEntry = false
                    )
                )
            }
        }
        // Seed two completed sessions today so Activity Studio reflects live progress immediately
        result.add(
            ActivitySession(
                id = "demo_sess_today_guitar",
                userId = "demo",
                date = today,
                categoryId = "cat_guitar",
                categoryNameSnapshot = "Guitar",
                subActivityId = "sub_guitar_3",
                subActivityNameSnapshot = "Finger Exercises",
                startMillis = nowBase - 5_400_000L,
                endMillis = nowBase - 4_500_000L,
                actualSeconds = 900,
                targetSeconds = 1800,
                notes = "Warmup finger exercises",
                status = TimerSessionState.COMPLETED.name,
                manualEntry = false
            )
        )
        result.add(
            ActivitySession(
                id = "demo_sess_today_reading",
                userId = "demo",
                date = today,
                categoryId = "cat_reading",
                categoryNameSnapshot = "Reading",
                subActivityId = "sub_reading_2",
                subActivityNameSnapshot = "Technical Books",
                startMillis = nowBase - 3_200_000L,
                endMillis = nowBase - 2_000_000L,
                actualSeconds = 1200,
                targetSeconds = 1800,
                notes = "Reading chapter on system architecture",
                status = TimerSessionState.COMPLETED.name,
                manualEntry = false
            )
        )
        return result.sortedByDescending { it.startMillis }
    }
}
