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
        <option value="pending" class="bg-gray-900 text-white">Pending</option>
        <option value="approved" class="bg-gray-900 text-white">Approved</option>
        <option value="rejected" class="bg-gray-900 text-white">Rejected</option>
      </select>

      <button @click="fetchReviews(0)" 
              class="px-4 py-2 bg-gradient-to-r from-cyan-500 to-blue-600 rounded-lg 
                     text-white font-medium shadow-md shadow-cyan-500/30 transition">
        Filter
      </button>

      <button @click="refreshAll" 
              class="ml-auto px-4 py-2 bg-gradient-to-r from-cyan-500 to-blue-600 rounded-lg 
                     text-white font-medium shadow-md shadow-purple-500/30 transition">
        Refresh Review List
      </button>
    </div>

    <!-- Reviews Table -->
    <section class="bg-white/5 p-6 rounded-2xl border border-cyan-400/20 shadow-lg space-y-3">
      <h2 class="text-xl font-semibold text-cyan-300 mb-4">Reviews</h2>
      <table class="w-full text-left border-collapse">
        <thead class="border-b border-white/10 text-cyan-300">
          <tr>
            <th class="p-2">ID</th>
            <th class="p-2">User</th>
            <th class="p-2">Book</th>
            <th class="p-2">Content</th>
            <th class="p-2">Status</th>
            <th class="p-2">Actions</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in reviews" :key="r.reviewId" class="border-b border-white/5 hover:bg-white/5">
            <td class="p-2">{{ r.reviewId }}</td>
            <td class="p-2">{{ r.username }}</td>
            <td class="p-2">{{ r.bookTitle }}</td>
            <td class="p-2 truncate max-w-xs">{{ r.content }}</td>
            <td class="p-2 capitalize"
                :class="{
                  'text-yellow-400': r.status === 'pending',
                  'text-green-400': r.status === 'approved',
                  'text-red-400': r.status === 'rejected'
                }">
              {{ r.status }}
            </td>

            <td class="p-2 space-x-2">
              <input type="hidden" :value="r.parentReviewId" />

              <!-- Approve / Reject -->
              <template v-if="r.status === 'pending'">
                <button @click="updateReview(r.reviewId, 'approved')" 
                        class="px-2 py-1 bg-green-500 hover:bg-green-600 rounded text-white text-sm">
                  Approve
                </button>
                <button @click="updateReview(r.reviewId, 'rejected')" 
                        class="px-2 py-1 bg-yellow-500 hover:bg-yellow-600 rounded text-white text-sm">
                  Reject
                </button>
              </template>

              <!-- Delete -->
              <button @click="handleDelete(r)" 
                      class="px-2 py-1 bg-red-500 hover:bg-red-600 rounded text-white text-sm">
                Delete
              </button>
            </td>
          </tr>

          <tr v-if="!reviews.length">
            <td colspan="6" class="text-center text-gray-400 py-3">No reviews found</td>
          </tr>
        </tbody>
      </table>
    </section>

    <!-- Pagination -->
    <div class="flex flex-wrap justify-center items-center gap-6 mt-4">
      
      <div class="flex items-center gap-2">
        <label class="text-gray-300 text-sm">Rows per page:</label>
        <select v-model.number="size" @change="fetchReviews(0)"
                class="px-2 py-1 rounded bg-white/10 border border-cyan-400/20 text-white text-sm
                       focus:outline-none focus:ring-2 focus:ring-cyan-500">
          <option value="5" class="bg-gray-900 text-white">5</option>
          <option value="10" class="bg-gray-900 text-white">10</option>
          <option value="20" class="bg-gray-900 text-white">20</option>
          <option value="50" class="bg-gray-900 text-white">50</option>
        </select>
      </div>

      <div class="flex items-center gap-4">
        <button :disabled="page === 0" @click="fetchReviews(page - 1)" 
                class="px-3 py-1 bg-white/10 border border-white/20 rounded-lg disabled:opacity-40">
          Prev
        </button>
        <span class="text-white/80 text-sm">
          Page {{ page + 1 }} / {{ totalPages }}
        </span>
        <button :disabled="page >= totalPages - 1" @click="fetchReviews(page + 1)" 
                class="px-3 py-1 bg-white/10 border border-white/20 rounded-lg disabled:opacity-40">
          Next
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from "vue"
import axios from "axios"

const reviews = ref([])
const page = ref(0)
const size = ref(10) 
const totalPages = ref(1)
const filters = ref({ username: "", status: "" })

function getToken() {
  return localStorage.getItem("token") || ""
}
function reqConfig() {
  const t = getToken()
  return { headers: t ? { Authorization: `Bearer ${t}` } : {} }
}

async function fetchReviews(p = 0) {
  try {
    const params = { page: p, size: size.value, ...filters.value } 
    const res = await axios.get("/api/reviews/getAllReviews", { params, ...reqConfig() })
    reviews.value = res.data.content || []
    page.value = res.data.pageable.pageNumber
    totalPages.value = res.data.totalPages
  } catch (e) {
    console.error(e)
    alert("Failed to load reviews")
  }
}

async function updateReview(id, status) {
  const userId = localStorage.getItem("userId")

  try {
    await axios.put(`/api/reviews/${id}/moderation?status=${status}&userId=${userId}`, {}, reqConfig())
    alert(`Review updated to ${status}`)
    await fetchReviews(page.value)
  } catch (e) {
    alert("Failed: " + (e.response?.data?.message || e.message))
  }
}

async function handleDelete(r) {
  try {
    if (!r.parentReviewId) {
      const confirmDelete = confirm("This is a parent review. Deleting it will also delete all its child comments. Continue?")
      if (!confirmDelete) return
    }

    const res = await axios.delete(`/api/deleteReviews/${r.reviewId}`, {
      params: { parentId: r.parentReviewId || null },
      ...reqConfig()
    })

    const result = res.data
    alert(`${result.message}`)
    await fetchReviews(page.value)
  } catch (e) {
    console.error(e)
    alert("Delete failed: " + (e.response?.data?.message || e.message))
  }
}

function refreshAll() {
  filters.value.username = ""
  filters.value.status = ""
  fetchReviews(0)
}

fetchReviews()
</script>
