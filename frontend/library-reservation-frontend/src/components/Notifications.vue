<template>
  <div class="p-6 rounded-2xl border border-cyan-400/20 bg-white/5 backdrop-blur shadow-xl">

    <div v-if="loading" class="text-gray-400 text-center py-6">Loading notifications...</div>

    <div v-else-if="!notifications.length" class="text-gray-400 text-center py-6">
      No notifications yet.
    </div>

    <ul v-else class="divide-y divide-white/10">
      <li
        v-for="n in notifications"
        :key="n.notificationId"
        :class="[
          'p-4 rounded-lg transition-all flex flex-col gap-2',
          n.isRead ? 'bg-white/5' : 'bg-cyan-500/10 border border-cyan-400/20 shadow-md shadow-cyan-500/10'
        ]"
      >
        <div class="flex justify-between items-start">
          <div class="flex-1">
            <div class="flex items-center gap-2">
              <h3 class="text-cyan-200 font-semibold">{{ n.subject }}</h3>
              
              <span
                v-if="!n.isRead"
                class="text-xs bg-cyan-500/30 text-cyan-200 px-2 py-0.5 rounded-full uppercase font-semibold tracking-wide"
              >
                NEW
              </span>
            </div>
            <p class="text-white/80 text-sm mt-1">{{ n.message }}</p>
          </div>

          <div class="flex flex-col items-end gap-2">
            <span class="text-xs text-gray-400">{{ formatDate(n.createdAt) }}</span>

            <button
              v-if="!n.isRead"
              @click="markAsRead(n)"
              class="px-3 py-1 bg-gradient-to-r from-cyan-500 to-blue-600 text-white text-xs rounded-lg shadow-md hover:scale-105 transition"
            >
              Mark as Read
            </button>

            <span v-else class="text-gray-400 text-xs italic">Read</span>
          </div>
        </div>
      </li>
    </ul>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import axios from "axios";

const notifications = ref([]);
const loading = ref(true);
const token = localStorage.getItem("token");
const userId = localStorage.getItem("userId");

async function fetchNotifications() {
  loading.value = true;
  try {
    const res = await axios.get("/api/notifications/user", {
      params: { userId },
      headers: { Authorization: `Bearer ${token}` },
    });
    notifications.value = res.data || [];
  } catch (e) {
    console.error(e);
    alert("Failed to load notifications.");
  } finally {
    loading.value = false;
  }
}

async function markAsRead(n) {
  if (n.isRead) return;
  try {
    await axios.patch(`/api/notifications/${n.notificationId}/read`, null, {
      headers: { Authorization: `Bearer ${token}` },
    });
    n.isRead = true;
  } catch (e) {
    console.error(e);
    alert(e.response?.data?.error || "Failed to mark as read.");
  }
}

function formatDate(d) {
  if (!d) return "-";
  const date = new Date(d);
  const pad = (n) => n.toString().padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

onMounted(fetchNotifications);
</script>

<style scoped>
ul::-webkit-scrollbar {
  width: 8px;
}
ul::-webkit-scrollbar-thumb {
  background-color: rgba(0, 255, 255, 0.2);
  border-radius: 4px;
}
</style>
