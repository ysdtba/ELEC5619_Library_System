<template>
  <section class="bg-white/5 p-6 rounded-2xl border border-cyan-400/20 shadow-lg space-y-4">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
      <h2 class="text-xl font-semibold text-cyan-300">Reservations</h2>
      <div class="flex gap-2">
        <input v-model="filters.username"
               placeholder="Filter by username"
               class="px-2 py-1 rounded bg-white/10 border border-white/20 text-sm text-white placeholder-gray-400"/>

        <input v-model="filters.bookTitle"
               placeholder="Filter by book title"
               class="px-2 py-1 rounded bg-white/10 border border-white/20 text-sm text-white placeholder-gray-400"/>

        <button @click="fetchWaitingList(0)"
                class="px-3 py-1 rounded-lg border border-white/20 bg-white/5 hover:bg-white/10 transition text-sm">
          Search
        </button>

        <button @click="resetFilters"
                class="px-3 py-1 rounded-lg border border-white/20 bg-white/5 hover:bg-white/10 transition text-sm">
          Reset
        </button>
      </div>
    </div>

    <!-- Table -->
    <table class="w-full text-left border-collapse">
      <thead class="border-b border-white/10 text-cyan-300">
        <tr>
          <th class="p-2">ID</th>
          <th class="p-2">User</th>
          <th class="p-2">Book</th>
          <th class="p-2">Reserved At</th>
          <th class="p-2">Status</th>
          <th class="p-2 text-center">Actions</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="r in waitingList" :key="r.reservationId" class="border-b border-white/5 hover:bg-white/5">
          <td class="p-2">{{ r.reservationId }}</td>
          <td class="p-2">{{ r.username }}</td>
          <td class="p-2">{{ r.bookTitle }}</td>
          <td class="p-2">{{ formatTime(r.reservedAt) }}</td>
          <td class="p-2 capitalize" :class="statusColor(r.status)">{{ r.status }}</td>

          <td class="p-2 text-center space-x-2">
            <!-- Approve Button -->
            <button
              @click="updateStatus(r.reservationId, 'active')"
              class="px-2 py-1 bg-gradient-to-r from-cyan-500 to-blue-600 rounded text-white text-sm shadow-md shadow-cyan-500/30
                     transition disabled:opacity-40 disabled:cursor-not-allowed"
              :disabled="r.status === 'cancelled' || r.status === 'completed'"
            >
              Approve
            </button>

            <!-- Cancel Button -->
            <button
              @click="updateStatus(r.reservationId, 'cancelled')"
              class="px-2 py-1 bg-gradient-to-r from-red-500 to-pink-600 rounded text-white text-sm shadow-md shadow-red-500/30
                     transition disabled:opacity-40 disabled:cursor-not-allowed"
              :disabled="r.status === 'cancelled' || r.status === 'completed'"
            >
              Cancel
            </button>
          </td>
        </tr>

        <tr v-if="!waitingList.length">
          <td colspan="6" class="text-center text-gray-400 py-3">No records found</td>
        </tr>
      </tbody>
    </table>

    <!-- Pagination -->
    <div class="flex flex-wrap justify-center items-center gap-6 pt-3">
      
      <div class="flex items-center gap-2">
        <label class="text-gray-300 text-sm">Rows per page:</label>
        <select v-model.number="size" @change="fetchWaitingList(0)"
                class="px-2 py-1 rounded bg-white/10 border border-cyan-400/20 text-white text-sm
                       focus:outline-none focus:ring-2 focus:ring-cyan-500">
          <option value="5" class="bg-gray-900 text-white">5</option>
          <option value="10" class="bg-gray-900 text-white">10</option>
          <option value="20" class="bg-gray-900 text-white">20</option>
          <option value="50" class="bg-gray-900 text-white">50</option>
        </select>
      </div>

      <div class="flex items-center gap-4">
        <button @click="fetchWaitingList(page - 1)" 
                :disabled="page <= 0"
                class="px-3 py-1 rounded bg-white/10 border border-white/20 hover:bg-white/20 disabled:opacity-30">
          Prev
        </button>
        <span class="text-white/70 text-sm">Page {{ page + 1 }} / {{ totalPages }}</span>
        <button @click="fetchWaitingList(page + 1)" 
                :disabled="page + 1 >= totalPages"
                class="px-3 py-1 rounded bg-white/10 border border-white/20 hover:bg-white/20 disabled:opacity-30">
          Next
        </button>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref } from "vue";
import axios from "axios";

function getToken() {
  return localStorage.getItem("token") || "";
}
function reqConfig() {
  const t = getToken();
  return { headers: t ? { Authorization: `Bearer ${t}` } : {} };
}

const waitingList = ref([]);
const page = ref(0);
const size = ref(5); 
const totalPages = ref(1);
const filters = ref({
  username: "",
  bookTitle: ""
});

function formatTime(d) {
  if (!d) return "-";
  const date = new Date(d);
  const pad = (n) => n.toString().padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function statusColor(status) {
  if (status === "active") return "text-green-400";
  if (status === "cancelled") return "text-red-400";
  if (status === "pending") return "text-yellow-400";
  return "text-gray-400";
}

async function fetchWaitingList(p = 0) {
  try {
    const params = {
      page: p,
      size: size.value, 
      username: filters.value.username || undefined,
      bookTitle: filters.value.bookTitle || undefined
    };
    const res = await axios.get("/api/reservations", { ...reqConfig(), params });
    waitingList.value = res.data.content || [];
    page.value = res.data.number;
    totalPages.value = res.data.totalPages;
  } catch (e) {
    waitingList.value = [];
  }
}

async function updateStatus(reservationId, status) {
  if (!confirm(`Are you sure you want to mark this record as ${status}?`)) return;
  try {
    await axios.put(`/api/reservations/${reservationId}/status`, { status }, reqConfig());
    alert("Operation successful");
    await fetchWaitingList(page.value);
  } catch (e) {
    alert("Operation failed: " + (e.response?.data?.message || e.message));
  }
}

function resetFilters() {
  filters.value.username = "";
  filters.value.bookTitle = "";
  fetchWaitingList(0);
}

fetchWaitingList();
</script>
