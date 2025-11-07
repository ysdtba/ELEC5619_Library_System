<template>
  <div class="space-y-6">
    <!-- Filter Section -->
    <div class="flex items-center gap-4">
      <input v-model="filters.username" placeholder="Filter by Username"
             class="px-3 py-2 rounded-lg bg-white/10 border border-white/20 text-white text-sm
                    focus:outline-none focus:ring-2 focus:ring-cyan-500"/>

      <select v-model="filters.status"
              class="px-3 py-2 rounded-lg bg-white/5 border border-cyan-400/20 
                     text-white text-sm backdrop-blur 
                     focus:outline-none focus:ring-2 focus:ring-cyan-500 focus:border-cyan-500">
        <option value="" class="bg-gray-900 text-white">All Status</option>
        <option value="active" class="bg-gray-900 text-white">Active</option>
        <option value="banned" class="bg-gray-900 text-white">Banned</option>
      </select>

      <!-- Filter -->
      <button @click="fetchUsers(0)" 
              class="px-4 py-2 bg-gradient-to-r from-cyan-500 to-blue-600 rounded-lg 
                     text-white font-medium shadow-md shadow-cyan-500/30 transition">
        Filter
      </button>

      <!-- Refresh -->
      <button @click="refreshAll" 
              class="ml-auto px-4 py-2 bg-gradient-to-r from-cyan-500 to-blue-600 rounded-lg 
                     text-white font-medium shadow-md shadow-purple-500/30 transition">
        Refresh User List
      </button>
    </div>

    <!-- Users Table -->
    <section class="bg-white/5 p-6 rounded-2xl border border-cyan-400/20 shadow-lg space-y-3">
      <h2 class="text-xl font-semibold text-cyan-300 mb-4">Users</h2>
      <table class="w-full text-left border-collapse">
        <thead class="border-b border-white/10 text-cyan-300">
          <tr>
            <th class="p-2">User ID</th>
            <th class="p-2">Username</th>
            <th class="p-2">Email</th>
            <th class="p-2">Role</th>
            <th class="p-2">Score</th>
            <th class="p-2">Status</th>
            <th class="p-2">Created</th>
            <th class="p-2">Last Updated</th>
            <th class="p-2">Actions</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="u in users" :key="u.userId" class="border-b border-white/5 hover:bg-white/5">
            <td class="p-2">{{ u.userId }}</td>
            <td class="p-2">{{ u.username }}</td>
            <td class="p-2">{{ u.email }}</td>
            <td class="p-2">{{ u.role }}</td>
            <td class="p-2">{{ u.score }}</td>

            <td class="p-2">
              <span :class="{
                  'text-green-400': u.status === 'active',
                  'text-red-400': u.status === 'banned'
                }">{{ u.status }}</span>
            </td>

            <td class="p-2">{{ formatDate(u.createdAt) }}</td>
            <td class="p-2">{{ formatDate(u.lastUpdated) }}</td>

            <td class="p-2 space-x-2">
              <button @click="toggleStatus(u)"
                      class="px-2 py-1 rounded text-white text-sm transition"
                      :class="u.status === 'active'
                        ? 'bg-red-500 hover:bg-red-600'
                        : 'bg-green-500 hover:bg-green-600'">
                {{ u.status === 'active' ? 'Ban' : 'Activate' }}
              </button>
            </td>
          </tr>

          <tr v-if="!users.length">
            <td colspan="9" class="text-center text-gray-400 py-3">No users found</td>
          </tr>
        </tbody>
      </table>
    </section>

    <!-- Pagination -->
    <div class="flex flex-wrap justify-center items-center gap-4 mt-4">

      <div class="flex items-center gap-2">
        <label class="text-gray-300 text-sm">Rows per page:</label>
        <select
          v-model.number="size"
          @change="fetchUsers(0)"
          class="px-2 py-1 rounded bg-white/10 border border-cyan-400/20 text-white text-sm
                focus:outline-none focus:ring-2 focus:ring-cyan-500"
        >
          <option value="5" class="bg-gray-900 text-white">5</option>
          <option value="10" class="bg-gray-900 text-white">10</option>
          <option value="20" class="bg-gray-900 text-white">20</option>
          <option value="50" class="bg-gray-900 text-white">50</option>
        </select>
      </div>

      <div class="flex items-center gap-4">
        <button
          :disabled="page === 0"
          @click="fetchUsers(page - 1)"
          class="px-3 py-1 bg-white/10 border border-white/20 rounded-lg disabled:opacity-40"
        >
          Prev
        </button>

        <span class="text-white/80 text-sm">
          Page {{ page + 1 }} / {{ totalPages }}
        </span>

        <button
          :disabled="page >= totalPages - 1"
          @click="fetchUsers(page + 1)"
          class="px-3 py-1 bg-white/10 border border-white/20 rounded-lg disabled:opacity-40"
        >
          Next
        </button>
      </div>
    </div>

  </div>
</template>

<script setup>
import { ref } from "vue";
import axios from "axios";

const users = ref([]);
const page = ref(0);
const size = ref(10); // ✅ 改为 ref，支持双向绑定
const totalPages = ref(1);
const filters = ref({ username: "", status: "" });

function getToken() {
  return localStorage.getItem("token") || "";
}
function reqConfig() {
  const t = getToken();
  return { headers: t ? { Authorization: `Bearer ${t}` } : {} };
}

async function fetchUsers(p = 0) {
  try {
    const params = {
      page: p,
      size: size.value, // ✅ 使用动态 size
      ...filters.value,
    };
    const res = await axios.get("/api/getAllUsers", { params, ...reqConfig() });
    users.value = res.data.content || [];
    page.value = res.data.currentPage;
    totalPages.value = res.data.totalPages;
  } catch (e) {
    console.error(e);
    alert("Failed to load users");
  }
}

async function toggleStatus(u) {
  try {
    const newStatus = u.status === "active" ? "banned" : "active";
    await axios.put(`/api/${u.userId}/status`, null, {
      params: { status: newStatus },
      ...reqConfig(),
    });
    u.status = newStatus;
    alert(`User ${u.username} is now ${newStatus}`);
  } catch (e) {
    console.error(e);
    alert("Failed to update user status: " + (e.response?.data?.message || e.message));
  }
}

function refreshAll() {
  filters.value.username = "";
  filters.value.status = "";
  fetchUsers(0);
}

function formatDate(d) {
  if (!d) return "-";
  const date = new Date(d);
  const pad = (n) => n.toString().padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

fetchUsers();
</script>

