export const ROLE_LABELS = {
  ROOT: '超级管理员',
  ADMIN: '平台管理员',
  CONTEST_ADMIN: '比赛管理员',
  PROBLEM_ADMIN: '题目管理员',
  USER: '普通用户',
} as const;

export type RoleType = keyof typeof ROLE_LABELS;

export const PROBLEM_ROLES: RoleType[] = ['ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN'];
export const CONTEST_ROLES: RoleType[] = ['ROOT', 'ADMIN', 'CONTEST_ADMIN'];
export const PLATFORM_ROLES: RoleType[] = ['ROOT', 'ADMIN'];
