<template>
  <div class="space-y-8">
    <!-- Add Book -->
    <section class="bg-white/5 p-6 rounded-2xl border border-cyan-400/20 shadow-lg space-y-4">
      <h2 class="text-xl font-semibold text-cyan-300">Add Book</h2>
      <div class="grid grid-cols-2 gap-3">
        <input v-model="bookForm.title" placeholder="Title" 
               class="w-full px-3 py-2 rounded-lg bg-white/10 border border-white/20 text-white 
                      focus:outline-none focus:ring-2 focus:ring-cyan-500" />
        <input v-model="bookForm.author" placeholder="Author" 
               class="w-full px-3 py-2 rounded-lg bg-white/10 border border-white/20 text-white 
                      focus:outline-none focus:ring-2 focus:ring-cyan-500" />
        <input v-model="bookForm.description" placeholder="Description" 
               class="col-span-2 w-full px-3 py-2 rounded-lg bg-white/10 border border-white/20 text-white 
                      focus:outline-none focus:ring-2 focus:ring-cyan-500" />
        <input v-model="bookForm.publisher" placeholder="Publisher" 
               class="w-full px-3 py-2 rounded-lg bg-white/10 border border-white/20 text-white 
                      focus:outline-none focus:ring-2 focus:ring-cyan-500" />

        <!-- Published Year -->
        <flat-pickr
        v-model="bookForm.publishedYear"
        :config="yearPickerConfig"
        placeholder="Publish year"
        class="w-full px-3 py-2 rounded-lg bg-white/10 border border-white/20 text-white
                focus:outline-none focus:ring-2 focus:ring-cyan-500 text-sm"
        />




        <input v-model="bookForm.isbn" placeholder="ISBN" 
               class="w-full px-3 py-2 rounded-lg bg-white/10 border border-white/20 text-white 
                      focus:outline-none focus:ring-2 focus:ring-cyan-500" />

        <!-- Total & Available Copies -->
        <input v-model="bookForm.copiesTotal" placeholder="Total Copies" 
               class="w-full px-3 py-2 rounded-lg bg-white/10 border border-white/20 text-white 
                      focus:outline-none focus:ring-2 focus:ring-cyan-500" />
        <input v-model="bookForm.copiesAvailable" placeholder="Available Copies" 
               class="w-full px-3 py-2 rounded-lg bg-white/10 border border-white/20 text-white 
                      focus:outline-none focus:ring-2 focus:ring-cyan-500" />
      </div>
      <button @click="addBook" 
              class="px-4 py-2 bg-gradient-to-r from-cyan-500 to-blue-600 rounded-lg 
                     text-white font-medium shadow-md shadow-cyan-500/30 transition">
        Add Book
      </button>
    </section>

    <!-- All Books with Pagination -->
    <section class="bg-white/5 p-6 rounded-2xl border border-cyan-400/20 shadow-lg space-y-3">
      <div class="flex items-center justify-between">
        <h2 class="text-xl font-semibold text-cyan-300">All Books</h2>
      </div>

      <table class="w-full text-left border-collapse">
        <thead class="border-b border-white/10 text-cyan-300">
          <tr>
            <th class="p-2">Title</th>
            <th class="p-2">Author</th>
            <th class="p-2">ISBN</th>
            <th class="p-2">Status</th>
            <th class="p-2">Total Copies</th>
            <th class="p-2">Action</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="b in allBooks" :key="b.bookId" class="border-b border-white/5 hover:bg-white/5">
            <td class="p-2">{{ b.title }}</td>
            <td class="p-2">{{ b.author }}</td>
            <td class="p-2">{{ b.isbn }}</td>
            <td class="p-2">
              <span :class="b.copiesAvailable > 0 ? 'text-green-400' : 'text-red-400'">
                {{ b.copiesAvailable > 0 ? 'Available' : 'Unavailable' }}
              </span>
            </td>
            <td class="p-2">{{ b.copiesTotal }}</td>
            <td class="p-2">
              <button @click="deleteBook(b.bookId)" 
                      class="px-3 py-1 bg-red-500 hover:bg-red-600 rounded-lg text-white text-sm">
                Delete
              </button>
            </td>
          </tr>
          <tr v-if="!allBooks.length">
            <td colspan="6" class="text-center text-gray-400 py-3">No books available</td>
          </tr>
        </tbody>
      </table>

      <!-- Pagination control -->
      <div class="flex justify-between items-center mt-4 text-sm">
        <!-- Select the number of items per page -->
        <div class="flex items-center gap-2">
          <span>Rows per page:</span>
          <select v-model.number="pageSize" @change="changePage(0)"
                  class="px-2 py-1 rounded-lg bg-white/5 border border-cyan-400/20 
                    text-white text-sm backdrop-blur 
                    focus:outline-none focus:ring-2 focus:ring-cyan-500 focus:border-cyan-500">
            <option :value="5" class="bg-gray-900 text-white">5</option>
            <option :value="10" class="bg-gray-900 text-white">10</option>
            <option :value="20" class="bg-gray-900 text-white">20</option>
          </select>
        </div>

        <!-- Page number information + button -->
        <div class="flex items-center gap-3">
          <button @click="changePage(currentPage - 1)" :disabled="currentPage === 0"
                  class="px-3 py-1 bg-white/10 rounded disabled:opacity-50">
            Prev
          </button>
          <span>
            Page {{ currentPage + 1 }} / {{ totalPages }} (Total: {{ totalElements }})
          </span>
          <button @click="changePage(currentPage + 1)" :disabled="currentPage >= totalPages - 1"
                  class="px-3 py-1 bg-white/10 rounded disabled:opacity-50">
            Next
          </button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref } from "vue"
import axios from "axios"
import flatPickr from "vue-flatpickr-component"
import "flatpickr/dist/flatpickr.css"
import monthSelectPlugin from "flatpickr/dist/plugins/monthSelect/index"
import "flatpickr/dist/plugins/monthSelect/style.css"

function getToken () {
  return localStorage.getItem("token") || "";
}
function reqConfig () {
  const t = getToken()
  return { headers: t ? { Authorization: `Bearer ${t}` } : {} }
}

const bookForm = ref({
  title: '', author: '', description: '',
  publisher: '', publishedYear: '', isbn: '',
  copiesTotal: '', copiesAvailable: ''
})

const allBooks = ref([])
const currentPage = ref(0)
const totalPages = ref(1)
const totalElements = ref(0)  
const pageSize = ref(5)        

const yearPickerConfig = {
  plugins: [
    new monthSelectPlugin({
      shorthand: true,
      dateFormat: "Y",
      altFormat: "Y",
      theme: "light"
    })
  ]
}

async function fetchBooks (page = 0) {
  try {
    const res = await axios.get(`/api/books/allBooks?page=${page}&size=${pageSize.value}`, reqConfig())
    allBooks.value = res.data.content
    currentPage.value = res.data.number
    totalPages.value = res.data.totalPages
    totalElements.value = res.data.totalElements  
  } catch {
    allBooks.value = []
  }
}

async function addBook () {
  try {
    await axios.post('/api/books', bookForm.value, reqConfig())  
    alert('Book added successfully')
    await fetchBooks()
  } catch (e) {
    alert('Failed to add: ' + (e.response?.data?.message || e.message))
  }
}

async function deleteBook (id) {
  if (!id) return
  if (!confirm("Are you sure to delete this book?")) return
  try {
    await axios.delete(`/api/books/${id}`, reqConfig())
    alert('Book deleted successfully')
    await fetchBooks(currentPage.value)
  } catch (e) {
    alert('Failed to delete: ' + (e.response?.data?.message || e.message))
  }
}

function changePage(page) {
  if (page >= 0 && page < totalPages.value) {
    fetchBooks(page)
  }
}

fetchBooks()
</script>

