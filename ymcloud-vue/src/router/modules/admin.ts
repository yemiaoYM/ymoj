import type { RouteRecordRaw } from 'vue-router';
import { CONTEST_ROLES, PLATFORM_ROLES, PROBLEM_ROLES, type RoleType } from '@/constants/role';
import Layout from '@/components/admin/AdminLayout.vue';

declare module 'vue-router' {
  interface RouteMeta {
    roles?: RoleType[];
  }
}

//admin模块
const adminRoutes = [
  {
    path: '/admin/login',
    name: 'AdminLogin',
    component: () => import('@/views/admin/AdminLogin.vue'),
    meta: { title: 'Admin Login' },
  },
  {
    path: '/admin',
    name: 'AdminContainer',
    redirect: '/admin/index',
    component: Layout,
    children: [
      //首页
      {
        path: 'index',
        name: 'Dashboard',
        component: () => import('@/views/admin/Dashboard.vue'),
        meta: { title: 'Admin Home', requireLogin: true },
      }
    ]
  },
  //缓冲加载页面
  {
    path: '/admin/:pathMatch(.*)*',
    component: Layout,
    meta: { hidden: true, requireLogin: true },
  }
]

export const menuRoutes: RouteRecordRaw[] = [
  {
    path: '/admin/monitor',
    name: 'AdminMonitor',
    component: Layout,
    meta: { title: '系统监控', icon: 'Monitor', requireLogin: true },
    children: [
      {
        path: 'server',
        name: 'AdminServerMonitor',
        component: () => import('@/views/admin/monitor/Server.vue'),
        meta: { title: '服务监控', roles: ['ROOT'] },
      },
      {
        path: 'user-online',
        name: 'AdminUserOnline',
        component: () => import('@/views/admin/monitor/UserOnline.vue'),
        meta: { title: '在线用户', roles: ['ROOT'] },
      },
    ],
  },
  {
    path: '/admin/user',
    name: 'AdminUser',
    component: Layout,
    meta: { title: '用户管理', icon: 'User', requireLogin: true },
    children: [
      {
        path: 'list',
        name: 'AdminUserList',
        component: () => import('@/views/admin/user/UserList.vue'),
        meta: { title: '用户列表', roles: PLATFORM_ROLES },
      },
    ],
  },
  {
    path: '/admin/problem',
    name: 'AdminProblem',
    component: Layout,
    meta: { title: '题目管理', icon: 'Tickets', requireLogin: true },
    children: [
      {
        path: 'list',
        name: 'AdminProblemList',
        component: () => import('@/views/admin/problem/ProblemList.vue'),
        meta: { title: '题目列表', roles: PROBLEM_ROLES },
      },
      {
        path: 'add',
        name: 'AdminAddProblem',
        component: () => import('@/views/admin/problem/Problem.vue'),
        meta: { title: '新增题目', roles: PROBLEM_ROLES },
      },
      {
        path: 'tag',
        name: 'AdminTagEdit',
        component: () => import('@/views/admin/problem/Tag.vue'),
        meta: { title: '标签管理', roles: PROBLEM_ROLES },
      },
    ],
  },
  {
    path: '/admin/contest',
    name: 'AdminContest',
    component: Layout,
    meta: { title: '比赛管理', icon: 'Trophy', requireLogin: true },
    children: [
      {
        path: 'list',
        name: 'AdminContestList',
        component: () => import('@/views/admin/contest/ContestList.vue'),
        meta: { title: '比赛列表', roles: CONTEST_ROLES },
      },
      {
        path: 'add',
        name: 'AdminContestAdd',
        component: () => import('@/views/admin/contest/Contest.vue'),
        meta: { title: '新增比赛', roles: CONTEST_ROLES },
      },
    ],
  },
  {
    path: '/admin/announcement',
    name: 'AdminAnnouncement',
    component: Layout,
    meta: { title: '公告管理', icon: 'Bell', requireLogin: true },
    children: [
      {
        path: 'list',
        name: 'AdminAnnouncementList',
        component: () => import('@/views/admin/announcement/AnnouncementList.vue'),
        meta: { title: '公告列表', roles: PLATFORM_ROLES },
      },
    ],
  },
  {
    path: '/admin/common',
    name: 'AdminCommon',
    component: Layout,
    meta: { title: '常用设置', icon: 'Setting', requireLogin: true },
    children: [
      {
        path: 'system-setting',
        name: 'AdminSystemSetting',
        component: () => import('@/views/admin/common/SystemSetting.vue'),
        meta: { title: '系统配置', roles: ['ROOT'] },
      },
      {
        path: 'carousel',
        name: 'AdminCarousel',
        component: () => import('@/components/admin/CarouselSetting.vue'),
        meta: { title: '轮播图管理', roles: PLATFORM_ROLES },
      },
      {
        path: 'file',
        name: 'AdminFileManage',
        component: () => import('@/views/admin/common/FileManage.vue'),
        meta: { title: '文件管理', roles: PLATFORM_ROLES },
      },
      {
        path: 'storage-config',
        name: 'AdminStorageConfig',
        component: () => import('@/views/admin/common/StorageConfig.vue'),
        meta: { title: '存储配置', roles: ['ROOT'] },
      },
    ],
  },
];

// 编辑及资源详情页按当前角色注册
export const dynamicRoutes: RouteRecordRaw[] = [
  //编辑题目路由
  {
    path: '/admin/problem',
    component: Layout,
    meta: { roles: PROBLEM_ROLES },
    children: [
      {
        path: 'edit/:id(\\d+)',
        name: 'AdminProblemEdit',
        component: () => import('@/views/admin/problem/Problem.vue'),
        meta: { title: 'Admin Problem Edit', requireLogin: true },
      }
    ]
  },
  //编辑比赛路由
  {
    path: '/admin/contest',
    component: Layout,
    meta: { roles: CONTEST_ROLES },
    children: [
      {
        path: 'edit/:id(\\d+)',
        name: 'AdminContestEdit',
        component: () => import('@/views/admin/contest/Contest.vue'),
        meta: { title: 'Admin Contest Edit', requireLogin: true },
      }
    ]
  },
  //比赛题目列表
  {
    path: '/admin/contest',
    component: Layout,
    meta: { roles: CONTEST_ROLES },
    children: [
      {
        path: ':id(\\d+)/problems',
        name: 'AdminContestProblemList',
        component: () => import('@/views/admin/contest/ContestProblemList.vue'),
        meta: { title: 'Admin Contest Problem List', requireLogin: true },
      }
    ]
  },
  //比赛参赛人员列表
  {
    path: '/admin/contest',
    component: Layout,
    meta: { roles: CONTEST_ROLES },
    children: [
      {
        path: ':id(\\d+)/users',
        name: 'AdminContestUserList',
        component: () => import('@/views/admin/contest/ContestUserList.vue'),
        meta: { title: 'Admin Contest User List', requireLogin: true },
      }
    ]
  },
  //题目测试用例列表
  {
    path: '/admin/problem',
    component: Layout,
    meta: { roles: PROBLEM_ROLES },
    children: [
      {
        path: ':id(\\d+)/testcases',
        name: 'AdminProblemCaseList',
        component: () => import('@/views/admin/problem/ProblemCase.vue'),
        meta: { title: 'Admin Problem Case List', requireLogin: true },
      }
    ]
  },
]


export default adminRoutes;
