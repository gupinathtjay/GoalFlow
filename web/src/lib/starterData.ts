import {
  ActivityCategory,
  ActivitySession,
  DailyRecord,
  Goal,
  ReminderItem,
  SubActivity,
  TaskItem,
} from '../types/models';
import { addDays, isoDayOfWeek } from './calendar';
import { isGuitarGoal } from './deterministic';

export const GUITAR_PRACTICE_TAGS = [
  'Chord practice',
  'Strumming',
  'Finger exercises',
  'Song practice',
  'Music theory',
];

export function create13StarterGoals(userId: string, startDate: string): Goal[] {
  return [
    {
      id: 'starter_01_gym', userId, title: 'Gym / Physical Fitness',
      description: 'Strength, cardio, and mobility training to stay energized and healthy.',
      category: 'Health & Fitness', iconName: 'fitness', colorHex: '#16A34A',
      kind: 'HABIT', trackingType: 'BOOLEAN', dailyTarget: 1, weeklyTarget: 5, monthlyTarget: 22,
      unit: 'session', priority: 'HIGH', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6],
      sortOrder: 0, startDate, checklistItems: [], starterKey: 'gym_fitness',
    },
    {
      id: 'starter_02_study', userId, title: 'Study / University',
      description: 'Focused academic coursework, lecture review, and assignments.',
      category: 'Education', iconName: 'school', colorHex: '#2563EB',
      kind: 'GOAL', trackingType: 'DURATION', dailyTarget: 90, weeklyTarget: 540, monthlyTarget: 2400,
      unit: 'minutes', priority: 'HIGH', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6],
      sortOrder: 1, startDate, checklistItems: [], starterKey: 'study_university',
    },
    {
      id: 'starter_03_reading', userId, title: 'Daily 30 Minutes Reading',
      description: 'Read non-fiction, engineering books, or literature every day.',
      category: 'Growth', iconName: 'menu_book', colorHex: '#7C3AED',
      kind: 'HABIT', trackingType: 'DURATION', dailyTarget: 30, weeklyTarget: 210, monthlyTarget: 900,
      unit: 'minutes', priority: 'MEDIUM', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6, 7],
      sortOrder: 2, startDate, checklistItems: [], starterKey: 'daily_reading',
    },
    {
      id: 'starter_04_english', userId, title: 'English Speaking Practice',
      description: 'Practice fluent articulation, pronunciation, and active speaking.',
      category: 'Communication', iconName: 'record_voice_over', colorHex: '#0891B2',
      kind: 'HABIT', trackingType: 'DURATION', dailyTarget: 20, weeklyTarget: 140, monthlyTarget: 600,
      unit: 'minutes', priority: 'MEDIUM', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6, 7],
      sortOrder: 3, startDate, checklistItems: [], starterKey: 'english_speaking',
    },
    {
      id: 'starter_05_cp', userId, title: 'Competitive Programming',
      description: 'Solve algorithmic challenges and sharpen data structures mastery.',
      category: 'Engineering', iconName: 'code', colorHex: '#EA580C',
      kind: 'GOAL', trackingType: 'QUANTITY', dailyTarget: 2, weeklyTarget: 14, monthlyTarget: 60,
      unit: 'problems', priority: 'HIGH', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6],
      sortOrder: 4, startDate, checklistItems: [], starterKey: 'competitive_programming',
    },
    {
      id: 'starter_06_webdev', userId, title: 'Learn Web Development',
      description: 'Build modern frontend & backend skills through hands-on modules.',
      category: 'Engineering', iconName: 'language', colorHex: '#3B82F6',
      kind: 'GOAL', trackingType: 'DURATION', dailyTarget: 45, weeklyTarget: 270, monthlyTarget: 1200,
      unit: 'minutes', priority: 'HIGH', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6],
      sortOrder: 5, startDate, checklistItems: [], starterKey: 'web_development',
    },
    {
      id: 'starter_07_wake_early', userId, title: 'Wake Up Early',
      description: 'Start the day before 6:30 AM with clear morning intention.',
      category: 'Discipline', iconName: 'wb_sunny', colorHex: '#F59E0B',
      kind: 'HABIT', trackingType: 'BOOLEAN', dailyTarget: 1, weeklyTarget: 7, monthlyTarget: 30,
      unit: 'morning', priority: 'MEDIUM', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6, 7],
      sortOrder: 6, startDate, checklistItems: [], starterKey: 'wake_up_early',
    },
    {
      id: 'starter_08_meditation', userId, title: 'Meditation / Prayer',
      description: 'Daily mindfulness, gratitude, and quiet spiritual reflection.',
      category: 'Mindfulness', iconName: 'self_improvement', colorHex: '#10B981',
      kind: 'HABIT', trackingType: 'DURATION', dailyTarget: 15, weeklyTarget: 105, monthlyTarget: 450,
      unit: 'minutes', priority: 'MEDIUM', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6, 7],
      sortOrder: 7, startDate, checklistItems: [], starterKey: 'meditation_prayer',
    },
    {
      id: 'starter_09_social_media', userId, title: 'No Unnecessary Social Media',
      description: 'Protect deep focus by avoiding mindless social media scrolling.',
      category: 'Discipline', iconName: 'do_not_disturb_on', colorHex: '#EF4444',
      kind: 'HABIT', trackingType: 'BOOLEAN', dailyTarget: 1, weeklyTarget: 7, monthlyTarget: 30,
      unit: 'focus day', priority: 'MEDIUM', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6, 7],
      sortOrder: 8, startDate, checklistItems: [], starterKey: 'no_social_media',
    },
    {
      id: 'starter_10_projects', userId, title: 'Personal Project Development',
      description: 'Ship meaningful personal software features and portfolio projects.',
      category: 'Engineering', iconName: 'rocket_launch', colorHex: '#6366F1',
      kind: 'GOAL', trackingType: 'DURATION', dailyTarget: 45, weeklyTarget: 270, monthlyTarget: 1200,
      unit: 'minutes', priority: 'HIGH', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6],
      sortOrder: 9, startDate, checklistItems: [], starterKey: 'personal_projects',
    },
    {
      id: 'starter_11_finance', userId, title: 'Financial Discipline',
      description: 'Log expenses, stick to daily budget, and eliminate impulse spending.',
      category: 'Finance', iconName: 'savings', colorHex: '#0D9488',
      kind: 'HABIT', trackingType: 'BOOLEAN', dailyTarget: 1, weeklyTarget: 7, monthlyTarget: 30,
      unit: 'check-in', priority: 'MEDIUM', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6, 7],
      sortOrder: 10, startDate, checklistItems: [], starterKey: 'financial_discipline',
    },
    {
      id: 'starter_12_community', userId, title: 'Help Others / Community Service',
      description: 'Mentor peers, contribute positively, or support community initiatives.',
      category: 'Community', iconName: 'volunteer_activism', colorHex: '#EC4899',
      kind: 'HABIT', trackingType: 'QUANTITY', dailyTarget: 1, weeklyTarget: 5, monthlyTarget: 20,
      unit: 'acts', priority: 'LOW', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6, 7],
      sortOrder: 11, startDate, checklistItems: [], starterKey: 'community_service',
    },
    {
      id: 'starter_13_guitar', userId, title: 'Guitar Practice – 30 Minutes Daily',
      description: 'Daily guitar mastery: chords, strumming, fingerstyle, songs, and theory.',
      category: 'Music', iconName: 'music_note', colorHex: '#D97706',
      kind: 'HABIT', trackingType: 'DURATION', dailyTarget: 30, weeklyTarget: 210, monthlyTarget: 900,
      unit: 'minutes', priority: 'HIGH', status: 'ACTIVE', scheduledDays: [1, 2, 3, 4, 5, 6, 7],
      sortOrder: 12, startDate, checklistItems: [], starterKey: 'guitar_practice',
    },
  ];
}

export function createStarterActivityCategories(userId: string, startDate: string): ActivityCategory[] {
  return [
    {
      id: 'cat_study', userId, name: 'Study',
      description: 'Deep academic, computer science, and engineering practice sessions.',
      iconName: 'school', colorHex: '#2563EB',
      dailyTargetSeconds: 5400, weeklyTargetSeconds: 32400, monthlyTargetSeconds: 144000,
      startDate, sortOrder: 0, status: 'ACTIVE', linkedGoalId: 'starter_02_study', starterKey: 'study',
    },
    {
      id: 'cat_guitar', userId, name: 'Guitar',
      description: 'Focused instrument mastery, technique drills, repertoire, and theory.',
      iconName: 'music_note', colorHex: '#D97706',
      dailyTargetSeconds: 1800, weeklyTargetSeconds: 12600, monthlyTargetSeconds: 54000,
      startDate, sortOrder: 1, status: 'ACTIVE', linkedGoalId: 'starter_13_guitar', starterKey: 'guitar',
    },
    {
      id: 'cat_reading', userId, name: 'Reading',
      description: 'Books, technical literature, spiritual wisdom, and news reading.',
      iconName: 'menu_book', colorHex: '#7C3AED',
      dailyTargetSeconds: 1800, weeklyTargetSeconds: 12600, monthlyTargetSeconds: 54000,
      startDate, sortOrder: 2, status: 'ACTIVE', linkedGoalId: 'starter_03_reading', starterKey: 'reading',
    },
    {
      id: 'cat_writing', userId, name: 'Writing',
      description: 'Journaling, engineering documentation, essays, and research drafts.',
      iconName: 'edit_note', colorHex: '#0D9488',
      dailyTargetSeconds: 1200, weeklyTargetSeconds: 8400, monthlyTargetSeconds: 36000,
      startDate, sortOrder: 3, status: 'ACTIVE', linkedGoalId: null, starterKey: 'writing',
    },
  ];
}

export function createStarterSubActivities(userId: string): SubActivity[] {
  const mk = (
    catId: string,
    prefix: string,
    iconName: string,
    colorHex: string,
    list: Array<[string, number]>
  ): SubActivity[] =>
    list.map(([name, targetSeconds], idx) => ({
      id: `sub_${prefix}_${idx + 1}`,
      userId,
      categoryId: catId,
      name,
      description: '',
      iconName,
      colorHex,
      targetSeconds,
      notes: '',
      sortOrder: idx,
      status: 'ACTIVE',
    }));

  return [
    ...mk('cat_study', 'study', 'school', '#2563EB', [
      ['University Study', 2400],
      ['Competitive Programming', 2400],
      ['Web Development', 2700],
      ['Database Management', 1800],
      ['Operating Systems', 1800],
      ['Mathematics', 1800],
      ['Research Work', 2400],
    ]),
    ...mk('cat_guitar', 'guitar', 'music_note', '#D97706', [
      ['Chord Practice', 600],
      ['Strumming Practice', 600],
      ['Finger Exercises', 600],
      ['Song Practice', 900],
      ['Music Theory', 600],
    ]),
    ...mk('cat_reading', 'reading', 'menu_book', '#7C3AED', [
      ['Bhagavad Gita', 900],
      ['Technical Books', 1200],
      ['Personal Development', 900],
      ['Newspaper', 600],
    ]),
    ...mk('cat_writing', 'writing', 'edit_note', '#0D9488', [
      ['Daily Journal', 600],
      ['Technical Documentation', 1200],
      ['Blog Writing', 1200],
      ['Research Writing', 1200],
    ]),
  ];
}

export function generateDemoRecords(goals: Goal[], today: string): DailyRecord[] {
  const records: DailyRecord[] = [];
  for (let daysAgo = 1; daysAgo <= 40; daysAgo++) {
    const date = addDays(today, -daysAgo);
    const dow = isoDayOfWeek(date);
    const isPerfect = [1, 2, 3, 6, 7, 10, 14, 15, 20, 21, 28].includes(daysAgo);
    if ([12, 25, 34].includes(daysAgo)) continue;

    goals.forEach((goal, idx) => {
      if (!goal.scheduledDays.includes(dow)) return;
      const hit = isPerfect || (daysAgo + idx) % 4 !== 0;
      const target = goal.dailyTarget;
      let actual = 0;
      if (isGuitarGoal(goal)) {
        actual = daysAgo % 7 === 0 ? 45 : hit ? 30 + ((daysAgo * 3) % 14) : 18;
      } else if (goal.trackingType === 'BOOLEAN') {
        actual = hit ? 1 : 0;
      } else if (goal.trackingType === 'DURATION') {
        actual = hit ? target : Math.floor(target * 0.65);
      } else if (goal.trackingType === 'QUANTITY') {
        actual = hit ? target : Math.max(0, target - 1);
      } else {
        actual = hit ? target : target * 0.5;
      }
      const completed = actual >= target && target > 0;
      if (actual > 0 || hit) {
        const tags = isGuitarGoal(goal)
          ? Array.from(
              new Set([
                GUITAR_PRACTICE_TAGS[daysAgo % GUITAR_PRACTICE_TAGS.length],
                GUITAR_PRACTICE_TAGS[(daysAgo + 2) % GUITAR_PRACTICE_TAGS.length],
              ])
            )
          : [];
        const notes = isGuitarGoal(goal) ? `Session ${tags.join(' & ')} (${Math.round(actual)}m)` : '';
        records.push({
          id: `${date}_${goal.id}`,
          userId: 'demo',
          date,
          goalId: goal.id,
          goalTitleSnapshot: goal.title,
          trackingType: goal.trackingType,
          targetValue: target,
          actualValue: actual,
          completed,
          notes,
          practiceTags: tags,
          checklistDoneIndices: [],
        });
      }
    });
  }

  const reading = goals.find((g) => g.starterKey === 'daily_reading');
  if (reading) {
    records.push({
      id: `${today}_${reading.id}`, userId: 'demo', date: today, goalId: reading.id,
      goalTitleSnapshot: reading.title, trackingType: reading.trackingType,
      targetValue: reading.dailyTarget, actualValue: 20, completed: false,
      notes: 'Reading chapter on system architecture', practiceTags: [], checklistDoneIndices: [],
    });
  }
  const guitar = goals.find((g) => isGuitarGoal(g));
  if (guitar) {
    records.push({
      id: `${today}_${guitar.id}`, userId: 'demo', date: today, goalId: guitar.id,
      goalTitleSnapshot: guitar.title, trackingType: guitar.trackingType,
      targetValue: 30, actualValue: 15, completed: false,
      notes: 'Warmup finger exercises', practiceTags: ['Finger exercises'], checklistDoneIndices: [],
    });
  }
  const wakeEarly = goals.find((g) => g.starterKey === 'wake_up_early');
  if (wakeEarly) {
    records.push({
      id: `${today}_${wakeEarly.id}`, userId: 'demo', date: today, goalId: wakeEarly.id,
      goalTitleSnapshot: wakeEarly.title, trackingType: wakeEarly.trackingType,
      targetValue: 1, actualValue: 1, completed: true, notes: '', practiceTags: [], checklistDoneIndices: [],
    });
  }
  return records;
}

export function generateDemoTasks(today: string): TaskItem[] {
  return [
    {
      id: 'demo_task_1', userId: 'demo',
      title: 'Complete Web Architecture Module 4',
      description: 'Finish hands-on API integration lab and deploy notes',
      dueDate: today, priority: 'HIGH', goalId: 'starter_06_webdev', completed: false,
    },
    {
      id: 'demo_task_2', userId: 'demo',
      title: 'Solve 2 Graph BFS/DFS Problems',
      description: 'Practice shortest path variations with clean complexity analysis',
      dueDate: today, priority: 'MEDIUM', goalId: 'starter_05_cp', completed: true,
    },
    {
      id: 'demo_task_3', userId: 'demo',
      title: 'Review Monthly Budget & Savings Transfer',
      description: 'Reconcile recurring subscriptions and automate savings',
      dueDate: addDays(today, 2), priority: 'MEDIUM', goalId: 'starter_11_finance', completed: false,
    },
    {
      id: 'demo_task_4', userId: 'demo',
      title: 'Submit University Lab Report Draft',
      description: 'Proofread citations and upload PDF before deadline',
      dueDate: addDays(today, -1), priority: 'HIGH', goalId: 'starter_02_study', completed: false,
    },
  ];
}

export function generateDemoActivitySessions(
  today: string,
  categories: ActivityCategory[],
  subActivities: SubActivity[]
): ActivitySession[] {
  const subsByCat = new Map<string, SubActivity[]>();
  for (const s of subActivities) {
    const arr = subsByCat.get(s.categoryId) ?? [];
    arr.push(s);
    subsByCat.set(s.categoryId, arr);
  }
  const result: ActivitySession[] = [];
  const nowBase = Date.now();
  for (let daysAgo = 1; daysAgo <= 28; daysAgo++) {
    if ([5, 12, 25].includes(daysAgo)) continue;
    const date = addDays(today, -daysAgo);
    const dayOffsetMs = daysAgo * 86_400_000;
    categories.forEach((cat, catIdx) => {
      if ((daysAgo + catIdx) % 3 === 2) return;
      const catSubs = subsByCat.get(cat.id) ?? [];
      const chosenSub = catSubs.length > 0 ? catSubs[(daysAgo + catIdx) % catSubs.length] : undefined;
      const actualSec =
        cat.id === 'cat_study'
          ? 2400 + (daysAgo % 3) * 900
          : cat.id === 'cat_guitar'
          ? 1200 + (daysAgo % 4) * 450
          : cat.id === 'cat_reading'
          ? 1200 + (daysAgo % 2) * 600
          : 900 + (daysAgo % 3) * 300;
      const startMillis = nowBase - dayOffsetMs - catIdx * 3_600_000 - actualSec * 1000;
      result.push({
        id: `demo_sess_${date}_${cat.id}`,
        userId: 'demo',
        date,
        categoryId: cat.id,
        categoryNameSnapshot: cat.name,
        subActivityId: chosenSub?.id ?? null,
        subActivityNameSnapshot: chosenSub?.name ?? null,
        startMillis,
        endMillis: startMillis + actualSec * 1000,
        actualSeconds: actualSec,
        targetSeconds: cat.dailyTargetSeconds,
        notes: chosenSub ? `Focused on ${chosenSub.name}` : `${cat.name} session`,
        status: 'COMPLETED',
        manualEntry: false,
      });
    });
  }

  result.push(
    {
      id: 'demo_sess_today_guitar', userId: 'demo', date: today,
      categoryId: 'cat_guitar', categoryNameSnapshot: 'Guitar',
      subActivityId: 'sub_guitar_3', subActivityNameSnapshot: 'Finger Exercises',
      startMillis: nowBase - 5_400_000, endMillis: nowBase - 4_500_000,
      actualSeconds: 900, targetSeconds: 1800, notes: 'Warmup finger exercises',
      status: 'COMPLETED', manualEntry: false,
    },
    {
      id: 'demo_sess_today_reading', userId: 'demo', date: today,
      categoryId: 'cat_reading', categoryNameSnapshot: 'Reading',
      subActivityId: 'sub_reading_2', subActivityNameSnapshot: 'Technical Books',
      startMillis: nowBase - 3_200_000, endMillis: nowBase - 2_000_000,
      actualSeconds: 1200, targetSeconds: 1800, notes: 'Reading chapter on system architecture',
      status: 'COMPLETED', manualEntry: false,
    }
  );
  return result.sort((a, b) => b.startMillis - a.startMillis);
}

export function createDefaultReminders(userId: string): ReminderItem[] {
  return [
    {
      id: 'rem_wake_early', userId, title: 'Wake Up Early',
      message: 'Start strong! Log your morning wake-up.', goalId: 'starter_07_wake_early',
      hour: 6, minute: 15, daysOfWeek: [1, 2, 3, 4, 5, 6, 7], enabled: false,
    },
    {
      id: 'rem_guitar', userId, title: 'Guitar Practice (30 min)',
      message: 'Pick up your guitar for your 30-minute daily session!', goalId: 'starter_13_guitar',
      categoryId: 'cat_guitar', hour: 18, minute: 30, daysOfWeek: [1, 2, 3, 4, 5, 6, 7], enabled: false,
    },
  ];
}
