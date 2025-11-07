<template>
  <div class="p-6 space-y-6 text-white">

    <!-- Header + Refresh Button -->
    <div class="flex items-center justify-between mb-4">
      <h2 class="text-xl font-semibold text-cyan-300">Book Waiting Lists</h2>
      <button
        @click="fetchGroupedWaitlist"
        :disabled="loading"
        class="px-4 py-2 rounded-lg bg-gradient-to-r from-cyan-500 to-blue-600 text-white text-sm font-medium shadow-md shadow-cyan-500/30 
                 hover:opacity-90 transition disabled:opacity-40 disabled:cursor-not-allowed"
      >
        {{ loading ? "Refreshing..." : "Refresh WaitingList" }}
      </button>
    </div>

    <!-- Loading / Empty -->
    <div v-if="loading" class="text-center text-gray-400 py-6">Loading...</div>
    <div v-else-if="!Object.keys(waitingGroups).length" class="text-center text-gray-400 py-6">
      No books currently have waiting lists.
    </div>

    <!-- Table -->
    <div v-else>
      <table class="w-full border-collapse text-left">
        <thead class="border-b border-cyan-400/30 text-cyan-300">
          <tr>
            <th class="p-3 text-sm font-semibold">Book ID</th>
            <th class="p-3 text-sm font-semibold">Book Title</th>
            <th class="p-3 text-sm font-semibold">Total Waiters</th>
            <th class="p-3 text-sm font-semibold">Earliest Join</th>
            <th class="p-3 text-sm font-semibold text-center">Expand</th>
          </tr>
        </thead>

        <tbody>
          <template v-for="(records, bookId) in waitingGroups" :key="bookId">
            <!-- FatherRow -->
            <tr class="border-b border-white/10 hover:bg-white/5 transition">
              <td class="p-3 text-gray-400">{{ bookId }}</td>
              <td class="p-3 font-semibold text-cyan-200">{{ records[0].bookTitle }}</td>
              <td class="p-3">{{ records.length }}</td>
              <td class="p-3 text-gray-400 text-sm">{{ formatDate(records[0].joinedAt) }}</td>
              <td class="p-3 text-center">
                <button
                  @click="toggleExpand(bookId)"
                  class="text-cyan-400 hover:text-cyan-200 transition"
                >
                  {{ expanded[bookId] ? "▲ Collapse" : "▼ Expand" }}
                </button>
              </td>
            </tr>

            <!-- SubTables -->
            <tr v-if="expanded[bookId]" :key="'sub-' + bookId">
              <td colspan="5" class="bg-white/5 border-t border-cyan-400/10 p-4">
                <table class="w-full text-sm text-white/90">
                  <thead class="text-cyan-300 border-b border-cyan-400/20">
                    <tr>
                      <th class="p-2">User ID</th>
                      <th class="p-2">Username</th>
                      <th class="p-2">Joined At</th>
                      <th class="p-2">Notify Time</th>
                      <th class="p-2">Expire Time</th>
                      <th class="p-2">Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr
                      v-for="r in records"
                      :key="r.userId + '-' + r.joinedAt"
                      class="border-b border-white/10 hover:bg-white/5"
                    >
                      <td class="p-2 text-gray-400">{{ r.userId }}</td>
                      <td class="p-2">{{ r.username }}</td>
                      <td class="p-2 text-gray-400">{{ formatDate(r.joinedAt) }}</td>
                      <td class="p-2 text-gray-400">{{ formatDate(r.notifyTime) }}</td>
                      <td class="p-2 text-gray-400">{{ formatDate(r.expireTime) }}</td>
                      <td class="p-2">
                        <span
                          :class="{
                            'text-yellow-400': r.status === 'waiting',
                            'text-blue-400': r.status === 'notified',
                            'text-green-400': r.status === 'borrowed',
                            'text-red-400': r.status === 'expired',
                          }"
                        >
                          {{ r.status }}
                        </span>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </td>
            </tr>
          </template>
        </tbody>
      </table>
    </div>
  </div>
</template>


<script setup>
import { ref, onMounted } from "vue";
import axios from "axios";

const waitingGroups = ref({});
const expanded = ref({});
const loading = ref(true);

const token = localStorage.getItem("token");

async function fetchGroupedWaitlist() {
  loading.value = true;
  try {
    const res = await axios.get("/api/waiting-list/waitinglist/grouped", {
      headers: { Authorization: `Bearer ${token}` },
    });
    waitingGroups.value = res.data.groupedWaitlist || {};
  } catch (e) {
    console.error(e);
    alert("Failed to load waiting list.");
  } finally {
    loading.value = false;
  }
}

function toggleExpand(bookId) {
  expanded.value[bookId] = !expanded.value[bookId];
}

function formatDate(d) {
  if (!d) return "-";
  const date = new Date(d);
  const pad = (n) => n.toString().padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}
onMounted(fetchGroupedWaitlist);
</script>
