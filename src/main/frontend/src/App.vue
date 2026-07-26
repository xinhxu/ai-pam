<template>
  <el-container style="min-height: 100vh">
    <el-header style="background: #1a1a2e; padding: 0 20px; display: flex; align-items: center">
      <h1 style="color: #e0e0e0; font-size: 18px; margin: 0">📊 AI-PAM 智能股票管理</h1>
      <el-menu
        mode="horizontal"
        :default-active="currentRoute"
        router
        style="margin-left: 40px; background: transparent; border-bottom: none"
        text-color="#ccc"
        active-text-color="#409eff"
      >
        <el-menu-item index="/holdings">我的持仓</el-menu-item>
        <el-menu-item index="/review">复盘报告</el-menu-item>
        <el-menu-item index="/history">历史报告</el-menu-item>
      </el-menu>
    </el-header>
    <el-main style="background: #f5f7fa; padding: 24px">
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const currentRoute = computed(() => route.path)
</script>
