<template>
  <div class="space-y-6">
    <!-- Filter Section -->
    <div class="flex items-center gap-4">
      <input
        v-model="filters.bookTitle"
        placeholder="Search by Book Title"
        class="px-3 py-2 rounded-lg bg-white/10 border border-white/20 text-white text-sm
               focus:outline-none focus:ring-2 focus:ring-cyan-500"
      />

      <select
        v-model="filters.status"
        class="px-3 py-2 rounded-lg bg-white/5 border border-cyan-400/20 
               text-white text-sm backdrop-blur 
               focus:outline-none focus:ring-2 focus:ring-cyan-500 focus:border-cyan-500"
      >
        <option value="pending" class="bg-gray-900 text-white">pending</option>
        <option value="active" class="bg-gray-900 text-white">Active</option>
        <option value="cancelled" class="bg-gray-900 text-white">Cancelled</option>
        <option value="completed" class="bg-gray-900 text-white">Completed</option>
      </select>

      <button
        @click="fetchReservations(0)"
        class="px-4 py-2 bg-gradient-to-r from-cyan-500 to-blue-600 rounded-lg 
               text-white font-medium shadow-md shadow-cyan-500/30 transition"
      >
        Filter
      </button>

      <button
        @click="resetFilters"
        class="ml-auto px-4 py-2 bg-gradient-to-r from-cyan-500 to-blue-600 rounded-lg 
                     text-white font-medium shadow-md shadow-purple-500/30 transition"
      >
        Refresh Reservation List
      </button>
    </div>

    <!-- Reservation Table -->
    <section class="bg-white/5 p-6 rounded-2xl border border-cyan-400/20 shadow-lg">
      <div v-if="loading" class="text-gray-400 text-center py-6">Loading...</div>

      <div v-else-if="!reservations.length" class="text-gray-400 text-center py-6">
        No reservations found.
      </div>

      <div v-else class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-white/90">
          <thead class="border-b border-cyan-400/30 text-cyan-300">
            <tr>
              <th class="p-3 text-sm font-semibold">#</th>
              <th class="p-3 text-sm font-semibold">Book Title</th>
              <th class="p-3 text-sm font-semibold">Username</th>
              <th class="p-3 text-sm font-semibold">Status</th>
              <th class="p-3 text-sm font-semibold">Reserved At</th>
              <th class="p-3 text-sm font-semibold text-center">Actions</th>
            </tr>
          </thead>

          <tbody>
            <tr
              v-for="(r, idx) in reservations"
              :key="r.reservationId"
              class="border-b border-white/10 hover:bg-white/5 transition"
            >
              <td class="p-3 text-sm text-gray-400">{{ idx + 1 + page * size }}</td>
              <td class="p-3 font-medium text-cyan-300">{{ r.bookTitle }}</td>
              <td class="p-3 text-gray-300">{{ r.username }}</td>
              <td class="p-3">
                <span
                  :class="{
                    'text-blue-400': r.status === 'pending',
                    'text-green-400': r.status === 'active',
                    'text-red-400': r.status === 'cancelled',
                    'text-yellow-400': r.status === 'completed'
                  }"
                >
                  {{ r.status }}
                </span>
              </td>
              <td class="p-3 text-gray-400 text-sm">{{ formatDate(r.reservedAt) }}</td>

              <td class="p-3 text-center">
                <button
                  v-if="r.status === 'active'"
                  @click="cancelReservation(r.reservationId)"
                  class="px-3 py-1 bg-gradient-to-r from-red-500 to-pink-600 text-white text-sm rounded-lg shadow-md shadow-red-500/30 
                        hover:opacity-90 transition"
                >
                  Cancel
                </button>

                <span v-else class="text-gray-500 text-xs italic">—</span>
              </td>
            </tr>
          </tbody>
        </table>

      </div>
    </section>

    <!-- Pagination -->
    <div class="flex justify-center items-center gap-4 mt-6">
      <button
        :disabled="page === 0"
        @click="fetchReservations(page - 1)"
        class="px-3 py-1 bg-white/10 border border-white/20 rounded-lg disabled:opacity-40"
      >
        Prev
      </button>
      <span>Page {{ page + 1 }} / {{ totalPages }}</span>
      <button
        :disabled="page >= totalPages - 1"
        @click="fetchReservations(page + 1)"
        class="px-3 py-1 bg-white/10 border border-white/20 rounded-lg disabled:opacity-40"
      >
        Next
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import axios from "axios";

// State
const reservations = ref([]);
const loading = ref(true);
const page = ref(0);
const totalPages = ref(1);
const size = 6;

const filters = ref({
  bookTitle: "",
  status: "active",
});

const token = localStorage.getItem("token");
const userId = localStorage.getItem("userId");

// Fetch reservations
async function fetchReservations(p = 0) {
  loading.value = true;
  try {
    const res = await axios.get("/api/reservations/getReservationsByUser", {
      params: {
        userId,
        status: filters.value.status || null,
        page: p,
        size,
      },
      headers: { Authorization: `Bearer ${token}` },
    });

    reservations.value = res.data.content || [];
    page.value = res.data.currentPage;
    totalPages.value = res.data.totalPages;
  } catch (e) {
    console.error(e);
    alert("Failed to load reservations");
  } finally {
    loading.value = false;
  }
}

async function cancelReservation(reservationId) {
  if (!confirm("Are you sure you want to cancel this reservation?")) return;

  try {
    await axios.put(
      `/api/reservations/${reservationId}/status`,
      { status: "cancelled" },
      { headers: { Authorization: `Bearer ${token}` } }
    );

    alert("Reservation cancelled successfully.");
    fetchReservations(page.value); 
  } catch (e) {
    console.error(e);
    alert("Failed to cancel reservation.");
  }
}


// Reset filters
function resetFilters() {
  filters.value = { bookTitle: "", status: "active" };
  fetchReservations(0);
}

// Format date
function formatDate(d) {
  if (!d) return "-";
  const date = new Date(d);
  const pad = (n) => n.toString().padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

onMounted(() => fetchReservations());
</script>
