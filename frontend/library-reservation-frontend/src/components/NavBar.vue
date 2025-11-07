<script setup lang="ts">
import { ref, computed, onMounted } from "vue";
import { useRouter } from "vue-router";
import axios from "axios";

const menuOpen = ref(false);
const router = useRouter();

const token = ref<string | null>(localStorage.getItem("token"));
const role = ref<string | null>(null);
const userId = ref<string | null>(localStorage.getItem("userId"));
const username = ref<string | null>(localStorage.getItem("username"));

// ✅ 新增：获取角色的函数
function getRole(): string {
  try {
    const r = localStorage.getItem("role");
    if (r) return r;
    const raw = localStorage.getItem("Librarian");
    if (raw) {
      const obj = JSON.parse(raw);
      return obj.role || "";
    }
  } catch {}
  return "";
}

const isLoggedIn = computed(() => !!token.value);
const isAdmin = computed(() => String(role.value || "").toLowerCase() === "librarian");

const logout = async () => {
  try {
    await axios.post("http://localhost:8080/api/auth/logout", {}, {
      headers: { Authorization: `Bearer ${token.value}` }
    });
  } catch (e) {
    console.warn("Logout request failed, clearing local data anyway.", e);
  }

  localStorage.removeItem("token");
  localStorage.removeItem("role");
  localStorage.removeItem("userId");
  localStorage.removeItem("username");
  localStorage.removeItem("Librarian");

  token.value = null;
  role.value = null;
  userId.value = null;
  username.value = null;

  router.push("/login");
  setTimeout(() => window.location.reload(), 0);
};

onMounted(() => {
  role.value = getRole();
});
</script>

<template>
  <header class="sticky top-0 z-20 backdrop-blur bg-black/20 border-b border-white/10">
    <div class="max-w-6xl mx-auto px-4 h-14 flex items-center justify-between">
      <!-- Left navigation -->
      <div class="hidden md:flex items-center gap-3 flex-1">
        <router-link to="/" class="px-3 py-1 rounded border border-white/20 bg-white/10 hover:bg-white/15">home</router-link>
        <router-link to="/contact" class="px-3 py-1 rounded border border-white/20 bg-white/10 hover:bg-white/15">contact</router-link>
        <router-link to="/UserRanking" class="px-3 py-1 rounded border border-white/20 bg-white/10 hover:bg-white/15">ranking</router-link>
        <!-- ✅ 管理员才显示 -->
        <router-link v-if="isAdmin" to="/admin" class="px-3 py-1 rounded border border-white/20 bg-white/10 hover:bg-white/15">admin</router-link>
      </div>

      <!-- Middle Title -->
      <div class="flex items-center gap-2 justify-center flex-1">
        <div class="h-8 w-8 rounded bg-gradient-to-tr from-cyan-500 to-blue-700 shadow" />
        <span class="text-white/90 font-semibold tracking-wide">Library Reservation & Review Hub</span>
      </div>

      <!-- Right side -->
      <div class="hidden md:flex items-center gap-2 text-sm flex-1 justify-end">
        <template v-if="!isLoggedIn">
          <router-link to="/login" class="px-3 py-1 rounded border border-white/20 bg-white/10 hover:bg-white/15 text-white/90">log in</router-link>
          <span class="text-white/70">|</span>
          <router-link to="/register" class="px-3 py-1 rounded border border-white/20 bg-white/10 hover:bg-white/15 text-white/90">register</router-link>
        </template>
        <template v-else>
          <router-link to="/profile" class="px-3 py-1 rounded border border-white/20 bg-white/10 hover:bg-white/15 text-white/90">user center</router-link>
          <button @click="logout" class="px-3 py-1 rounded border border-red-500 bg-red-600/80 hover:bg-red-600 text-white/90">logout</button>
        </template>
      </div>

      <!-- Small screen menu button -->
      <button class="md:hidden text-white" @click="menuOpen = !menuOpen">☰</button>
    </div>

    <!-- Expanded menu on small screen -->
    <div v-if="menuOpen" class="md:hidden px-4 pb-3 space-y-2 bg-black/30">
      <router-link to="/" class="block py-2 text-white/80 hover:text-white">home</router-link>
      <router-link to="/contact" class="block py-2 text-white/80 hover:text-white">contact</router-link>
      <router-link to="/UserRanking" class="block py-2 text-white/80 hover:text-white">ranking</router-link>
      <!-- ✅ 管理员才显示 -->
      <router-link v-if="isAdmin" to="/admin" class="block py-2 text-white/80 hover:text-white">admin</router-link>
      <div class="pt-2 border-t border-white/10" />
      <template v-if="!isLoggedIn">
        <router-link to="/login" class="block py-2 text-white/80 hover:text-white">log in</router-link>
        <router-link to="/register" class="block py-2 text-white/80 hover:text-white">register</router-link>
      </template>
      <template v-else>
        <router-link to="/profile" class="block py-2 text-white/80 hover:text-white">user center</router-link>
        <button @click="logout" class="block py-2 text-red-400 hover:text-red-500">logout</button>
      </template>
    </div>
  </header>
</template>

