<template>
  <div class="bg-white/5 p-6 rounded-2xl border border-cyan-400/20 shadow-lg">

    <div v-if="loading" class="text-gray-400 text-center py-6">Loading...</div>

    <div v-else-if="!waitlist.length" class="text-gray-400 text-center py-6">
      You are not in any waiting list.
    </div>

    <div v-else class="overflow-x-auto">
      <table class="w-full text-left border-collapse text-white/90">
        <thead class="border-b border-cyan-400/30 text-cyan-300">
          <tr>
            <th class="p-3 text-sm font-semibold">Book Title</th>
            <th class="p-3 text-sm font-semibold">My Position</th>
            <th class="p-3 text-sm font-semibold">Total Waiters</th>
            <th class="p-3 text-sm font-semibold">Joined At</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="item in waitlist"
            :key="item.bookId"
            class="border-b border-white/10 hover:bg-white/5 transition"
          >
            <td class="p-3 font-medium text-cyan-300">{{ item.bookTitle }}</td>
            <td class="p-3 text-lg font-bold text-blue-400">
              #{{ item.rankPosition }}
            </td>
            <td class="p-3 text-gray-300">{{ item.totalWaiters }}</td>
            <td class="p-3 text-gray-400 text-sm">{{ formatDate(item.joinedAt) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import axios from "axios";

const waitlist = ref([]);
const loading = ref(true);
const token = localStorage.getItem("token");
const userId = localStorage.getItem("userId");

async function fetchWaitlist() {
  loading.value = true;
  try {
    const res = await axios.get("/api/waiting-list/getUserWaitingList", {
      params: { userId },
      headers: { Authorization: `Bearer ${token}` },
    });
    waitlist.value = res.data || [];
  } catch (e) {
    console.error(e);
    alert("Failed to load waiting list.");
  } finally {
    loading.value = false;
  }
}

function formatDate(d) {
  if (!d) return "-";
  const date = new Date(d);
  const pad = (n) => n.toString().padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

onMounted(() => fetchWaitlist());
</script>
