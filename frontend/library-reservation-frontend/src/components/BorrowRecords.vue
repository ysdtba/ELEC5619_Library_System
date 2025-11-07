<template>
  <div class="space-y-6">
    <!-- Tabs -->
    <div class="flex gap-4 border-b border-cyan-400/20 pb-2">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        @click="changeTab(tab.key)"
        :class="tabClass(tab.key)"
      >
        {{ tab.label }}
      </button>
    </div>

    <!-- Borrow List -->
    <section class="bg-white/5 p-6 rounded-2xl border border-cyan-400/20 shadow-lg">
      <div v-if="loading" class="text-gray-400 text-center py-6">Loading...</div>

      <div v-else-if="!records.length" class="text-gray-400 text-center py-6">
        No {{ activeTab }} records found.
      </div>

      <div v-else class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-white/90">
          <thead class="border-b border-cyan-400/30 text-cyan-300">
            <tr>
              <th class="p-3 text-sm font-semibold">#</th>
              <th class="p-3 text-sm font-semibold">Book Title</th>
              <th class="p-3 text-sm font-semibold">Status</th>
              
              <th class="p-3 text-sm font-semibold">Borrow Date</th>

              <th
                v-if="activeTab === 'returned'"
                class="p-3 text-sm font-semibold"
              >
                Return Date
              </th>

              <th
                v-if="activeTab === 'borrowed'"
                class="p-3 text-sm font-semibold text-center"
              >
                Action
              </th>
            </tr>
          </thead>

          <tbody>
            <tr
              v-for="(r, idx) in records"
              :key="r.bookId + '-' + (r.borrowDate || r.returnDate)"
              class="border-b border-white/10 hover:bg-white/5 transition"
            >
              <td class="p-3 text-sm text-gray-400">{{ idx + 1 + page * size }}</td>
              <td class="p-3 font-medium text-cyan-300">{{ r.bookTitle }}</td>
              <td class="p-3">
                <span
                  :class="{
                    'text-green-400': r.status === 'borrowed',
                    'text-yellow-400': r.status === 'returned'
                  }"
                >
                  {{ r.status }}
                </span>
              </td>

              <td class="p-3 text-gray-300 text-sm">
                {{ formatDate(r.borrowDate) }}
              </td>

          
              <td
                v-if="activeTab === 'returned'"
                class="p-3 text-gray-300 text-sm"
              >
                {{ formatDate(r.returnDate) }}
              </td>

              <td
                v-if="activeTab === 'borrowed'"
                class="p-3 text-center"
              >
                <button
                  v-if="r.status === 'borrowed'"
                  @click="returnBook(r)"
                  :disabled="actionLoading[r.bookTitle]"
                  class="px-3 py-1 text-sm rounded-lg bg-gradient-to-r from-cyan-500 to-blue-600 
                         hover:opacity-90 disabled:opacity-50 transition font-semibold"
                >
                  <span v-if="actionLoading[r.bookTitle]">Returning...</span>
                  <span v-else>Return</span>
                </button>

                <span v-else class="text-gray-500 text-sm italic">-</span>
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
        @click="fetchRecords(page - 1)"
        class="px-3 py-1 bg-white/10 border border-white/20 rounded-lg disabled:opacity-40"
      >
        Prev
      </button>
      <span>Page {{ page + 1 }} / {{ totalPages }}</span>
      <button
        :disabled="page >= totalPages - 1"
        @click="fetchRecords(page + 1)"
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

// Tabs
const tabs = [
  { key: "borrowed", label: "Borrowed Books" },
  { key: "returned", label: "Returned Books" },
];

const activeTab = ref("borrowed");
const records = ref([]);
const loading = ref(true);
const page = ref(0);
const totalPages = ref(1);
const size = 6;


const actionLoading = ref({});

const token = localStorage.getItem("token");
const userId = localStorage.getItem("userId");

function changeTab(tabKey) {
  if (activeTab.value !== tabKey) {
    activeTab.value = tabKey;
    fetchRecords(0);
  }
}

function tabClass(key) {
  return [
    "px-4 py-2 rounded-lg font-medium transition",
    activeTab.value === key
      ? "bg-gradient-to-r from-cyan-500 to-blue-600 text-white shadow-md shadow-cyan-500/30"
      : "bg-white/5 text-gray-300 hover:bg-white/10",
  ];
}

async function fetchRecords(p = 0) {
  loading.value = true;
  try {
    const res = await axios.get("/api/books/getBorrowRecordsById", {
      params: {
        userId,
        status: activeTab.value,
        page: p,
        size,
      },
      headers: { Authorization: `Bearer ${token}` },
    });

    records.value = res.data.content || [];
    page.value = res.data.currentPage;
    totalPages.value = res.data.totalPages;
  } catch (e) {
    console.error("Borrow records load failed:", e);
    alert("Failed to load borrow records");
  } finally {
    loading.value = false;
  }
}

async function returnBook(record) {
  if (!confirm(`Confirm return "${record.bookTitle}"?`)) return;

  actionLoading.value[record.bookTitle] = true;
  try {
    await axios.post(`/api/books/${record.bookId}/return`,
      null, 
      {
        params: { userId }, 
        headers: {
          Authorization: `Bearer ${token}`
        }
      })

    alert(`"${record.bookTitle}" returned successfully.`);
    fetchRecords(page.value); 
  } catch (e) {
    console.error("Return failed:", e);
    alert("Failed to return book.");
  } finally {
    actionLoading.value[record.bookTitle] = false;
  }
}

function formatDate(d) {
  if (!d) return "-";
  const date = new Date(d);
  const pad = (n) => n.toString().padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}
onMounted(() => fetchRecords());
</script>
