<template>
  <el-container class="layout-container">
    <!-- 左侧侧边栏 -->
    <el-aside width="200px" class="aside">
      <div class="logo">宠物医院系统</div>
      <el-menu
        active-text-color="#ffd04b"
        background-color="#304156"
        text-color="#fff"
        router
        default-active="/medicalRecord/list"
      >
        <!-- 这里以后放 A、B、C 各自的菜单 -->
        <el-menu-item index="/medicalRecord/list">
          <el-icon><Document /></el-icon>
          <span>病历管理 (C)</span>
        </el-menu-item>
        <el-menu-item index="/medicine">
          <el-icon><FirstAidKit /></el-icon>
          <span>药品库存 (C)</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <!-- 右侧主体 -->
    <el-container>
      <el-header class="header">
        <span>欢迎回来，管理员</span>
      </el-header>

      <!-- 路由出口：你的页面会显示在这里 -->
      <el-main>
        <router-view></router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { Document, FirstAidKit } from "@element-plus/icons-vue";
</script>

<style scoped>
.layout-container {
  height: 100vh;
}
.aside {
  background-color: #304156;
}
.logo {
  height: 60px;
  line-height: 60px;
  text-align: center;
  color: white;
  font-weight: bold;
  font-size: 18px;
}
.header {
  background-color: #fff;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
}
</style>
