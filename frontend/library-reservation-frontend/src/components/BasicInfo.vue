<template>
  <div>
    <!-- Loading -->
    <div v-if="loading" class="text-gray-400 text-center py-4">
      Loading user information...
    </div>

    <!-- not log in -->
    <div v-else-if="!profile" class="text-red-400 text-center py-4">
      Please log in first.
    </div>

    <!-- User Info -->
    <div v-else class="grid md:grid-cols-2 gap-6">
      <div
        v-for="(value, key) in userInfo"
        :key="key"
        class="p-4 rounded-xl bg-white/5 border border-white/10 hover:bg-white/10 
               transition shadow-md shadow-cyan-500/10 flex flex-col"
      >
        <span class="text-cyan-300 text-sm">{{ key }}</span>
        <span class="text-white text-lg font-medium break-words">{{ value }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from "vue";
import axios from "axios";

const profile = ref(null);
const loading = ref(true);

onMounted(async () => {
  try {
    const token = localStorage.getItem("token");
    if (!token) {
      loading.value = false;
      return;
    }

    const res = await axios.get("api/users/me", {
      headers: { Authorization: `Bearer ${token}` }
    });

    profile.value = res.data;
  } catch (e) {
    console.error("Failed to fetch user info:", e);
  } finally {
    loading.value = false;
  }
});

const userInfo = computed(() => ({
  "Username": profile.value?.username,
  "Email": profile.value?.email,
  "Role": profile.value?.role,
  "Status": profile.value?.status,
  "Activity Score": profile.value?.activityScore ?? 0,
  "Created At": formatDate(profile.value?.createdAt),
  "Last Updated": formatDate(profile.value?.pointsUpdatedAt)
}));

function formatDate(d) {
  if (!d) return "-";
  const date = new Date(d);
  const pad = (n) => n.toString().padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}
</script>
