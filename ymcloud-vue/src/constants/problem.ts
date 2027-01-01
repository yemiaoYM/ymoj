/** 题目难度等级；前后台筛选和标签共用。 */
export const PROBLEM_DIFFICULTIES = [
  { value: 1, label: '基础', english: 'Basic', type: 'info' },
  { value: 2, label: '进阶', english: 'Intermediate', type: 'success' },
  { value: 3, label: '挑战', english: 'Challenge', type: 'primary' },
  { value: 4, label: '高阶', english: 'Advanced', type: 'warning' },
  { value: 5, label: '大师', english: 'Master', type: 'danger' },
] as const;

/**
 * 判题方式，与比赛计分模式独立维护
 */
export type ProblemJudgeMode = 'default' | 'spj' | 'interactive';

/**
 * 题目判题方式选项
 */
export const PROBLEM_JUDGE_MODES = [
  { value: 'default', label: '普通判题' },
  { value: 'spj', label: '特殊判题' },
  { value: 'interactive', label: '交互判题' },
] as const;

/**
 * 原题公开范围，与比赛访问类型分别维护
 */
export const PROBLEM_VISIBILITY = {
  PUBLIC: 1,
  PRIVATE: 2,
  CONTEST_EXCLUSIVE: 3,
} as const;
