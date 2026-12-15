import React from 'react';
import {
  Activity,
  BarChart3,
  BookOpen,
  Calendar,
  Code2,
  Compass,
  Dumbbell,
  Edit3,
  Flag,
  Flame,
  GraduationCap,
  HeartHandshake,
  History,
  Home,
  Languages,
  LayoutDashboard,
  Menu,
  Mic,
  Music,
  PiggyBank,
  Rocket,
  ShieldBan,
  SlidersHorizontal,
  Sparkles,
  Star,
  Sun,
  Timer,
  Upload,
  CheckSquare,
  Bell,
} from 'lucide-react';

export const ICON_CHOICES = [
  { name: 'timer', label: 'Timer' },
  { name: 'school', label: 'Study' },
  { name: 'music_note', label: 'Music' },
  { name: 'menu_book', label: 'Reading' },
  { name: 'edit_note', label: 'Writing' },
  { name: 'code', label: 'Coding' },
  { name: 'fitness', label: 'Fitness' },
  { name: 'self_improvement', label: 'Meditation' },
  { name: 'language', label: 'Language' },
  { name: 'rocket_launch', label: 'Build' },
  { name: 'savings', label: 'Finance' },
  { name: 'volunteer_activism', label: 'Gratitude' },
  { name: 'dashboard', label: 'Home' },
  { name: 'calendar', label: 'Planner' },
  { name: 'analytics', label: 'Analytics' },
  { name: 'flag', label: 'Goal' },
  { name: 'star', label: 'Star' },
  { name: 'sparkles', label: 'Focus' },
];

export function GoalFlowIcon({
  name,
  className = 'w-5 h-5',
  style,
}: {
  name?: string | null;
  className?: string;
  style?: React.CSSProperties;
}) {
  const key = (name || '').toLowerCase();
  const props = { className, style };
  switch (key) {
    case 'dashboard':
    case 'home':
      return <LayoutDashboard {...props} />;
    case 'calendar':
    case 'calendar_month':
      return <Calendar {...props} />;
    case 'timer':
    case 'studio':
      return <Timer {...props} />;
    case 'analytics':
    case 'bar_chart':
      return <BarChart3 {...props} />;
    case 'menu':
    case 'more':
      return <Menu {...props} />;
    case 'fitness':
    case 'fitness_center':
      return <Dumbbell {...props} />;
    case 'school':
      return <GraduationCap {...props} />;
    case 'menu_book':
      return <BookOpen {...props} />;
    case 'record_voice_over':
      return <Mic {...props} />;
    case 'code':
      return <Code2 {...props} />;
    case 'language':
      return <Languages {...props} />;
    case 'wb_sunny':
      return <Sun {...props} />;
    case 'self_improvement':
      return <Compass {...props} />;
    case 'do_not_disturb_on':
      return <ShieldBan {...props} />;
    case 'rocket_launch':
      return <Rocket {...props} />;
    case 'savings':
      return <PiggyBank {...props} />;
    case 'volunteer_activism':
      return <HeartHandshake {...props} />;
    case 'music_note':
      return <Music {...props} />;
    case 'edit_note':
      return <Edit3 {...props} />;
    case 'flag':
      return <Flag {...props} />;
    case 'star':
      return <Star {...props} />;
    case 'history':
      return <History {...props} />;
    case 'tune':
      return <SlidersHorizontal {...props} />;
    case 'sparkles':
      return <Sparkles {...props} />;
    case 'flame':
      return <Flame {...props} />;
    case 'tasks':
      return <CheckSquare {...props} />;
    case 'bell':
      return <Bell {...props} />;
    case 'import_export':
      return <Upload {...props} />;
    case 'activity':
      return <Activity {...props} />;
    default:
      return <Home {...props} />;
  }
}
