import { createRouter, createWebHistory } from "vue-router";
import Login from "../views/login/Login.vue";
import MainLayout from "../views/layout/MainLayout.vue";
import RecordList from "../views/medicalRecord/RecordList.vue";

const routes = [
  {
    path: "/login",
    name: "Login",
    component: Login,
  },
  {
    path: "/",
    component: MainLayout,
    redirect: "/medicalRecord/list",
    children: [
      {
        path: "medicalRecord/list",
        name: "RecordList",
        component: RecordList,
      },
    ],
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

// 简单的路由守卫
router.beforeEach((to, from, next) => {
  if (to.path !== "/login") {
    // 这里以后要换成真实的判断，比如有没有 token
    const isLogin = true; // 暂时强制放行方便看效果，以后改成 false
    if (!isLogin) {
      next("/login");
    } else {
      next();
    }
  } else {
    next();
  }
});

export default router;
