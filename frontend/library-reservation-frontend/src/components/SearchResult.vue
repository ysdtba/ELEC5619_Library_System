<template>
  <div class="min-h-screen flex flex-col relative overflow-hidden bg-gradient-to-br from-gray-950 via-gray-900 to-gray-950 text-white">
    <!-- Particle Background -->
    <vue-particles id="tsparticles" :options="particlesOptions" />

    <NavBar />

    <main class="flex-1 relative z-10">
      <div class="max-w-6xl mx-auto px-4 py-10">
        <!-- Search Title -->
        <h1 class="text-xl font-semibold mb-6">
          Search results for "{{ route.query.keyword }}"
        </h1>

        <!-- Search results list -->
        <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
          <div
            v-for="book in books"
            :key="book.bookId"
            class="flex items-center justify-between p-4 rounded-xl border border-white/10 bg-white/5 hover:bg-cyan-500/5 transition-all"
            @click="goToDetail(book.bookId)"
          >
            <!-- Left status -->
            <div>
              <div class="font-bold text-lg">{{ book.title }}</div>
              <div class="text-sm text-white/70">By {{ book.author }}</div> 
            <div
              class="text-sm font-medium mt-1"
              :class="{
                'text-green-400': book.copiesAvailable > 0,
                'text-red-400': book.copiesAvailable === 0 && !isLoggedIn,
                'text-yellow-400': isLoggedIn && book.alreadyBorrowed
              }"
            >
              {{ getStatus(book) }}
            </div>
            </div>

            <!-- Right button -->
            <div @click.stop>
              <!-- Not logged in -->
              <button
                v-if="!isLoggedIn"
                class="px-4 py-2 rounded-lg bg-gray-700 text-gray-400 cursor-not-allowed"
                @click="router.push({ name: 'login' })"
              >
                Please log in first.
              </button>

              <!-- Logged in: Borrow books -->
              <button
                v-else-if="book.copiesAvailable > 0 && !book.alreadyBorrowed"
                @click="borrow(book.bookId)"
                class="px-4 py-2 rounded-lg bg-cyan-600 hover:bg-cyan-700 text-white font-semibold shadow-md shadow-cyan-500/30 transition-all"
              >
                Borrow
              </button>

              <!-- Logged in: Borrowed -->
              <button
                v-else-if="book.alreadyBorrowed"
                @click="returnBook(book.bookId)"
                class="px-4 py-2 rounded-lg bg-blue-600 hover:bg-blue-700 text-white font-semibold shadow-md shadow-blue-500/30 transition-all"
              >
                Return
              </button>

              <!-- Logged in: Unable to borrow → Make a reservation -->
              <button
                v-else
                @click="reserve(book.bookId)"
                class="px-4 py-2 rounded-lg border border-white/20 hover:bg-cyan-700 text-white font-medium transition-all"
              >
                Reserve
              </button>
            </div>

          </div>
        </div>

        <!-- No results -->
        <div v-if="books.length === 0" class="text-white/50 text-center mt-10">
          No results found...
        </div>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import axios from 'axios'
import NavBar from './NavBar.vue'

const route = useRoute()
const router = useRouter()

const books = ref<any[]>([])
const isLoggedIn = ref(false)

function goToDetail(id: string) {
  router.push({ name: 'book-detail', params: { id } })
}

const particlesOptions = ref({
  background: { color: 'transparent' },
  fpsLimit: 60,
  interactivity: {
    events: { onHover: { enable: true, mode: 'repulse' }, resize: true },
    modes: { repulse: { distance: 100, duration: 0.4 } }
  },
  particles: {
    color: { value: ['#06b6d4', '#3b82f6', '#a855f7'] },
    links: { color: '#38bdf8', distance: 120, enable: true, opacity: 0.3, width: 1 },
    move: { enable: true, speed: 1, outModes: { default: 'bounce' } },
    number: { value: 80, density: { enable: true, area: 800 } },
    opacity: { value: 0.5 },
    shape: { type: 'circle' },
    size: { value: { min: 1, max: 4 } }
  },
  detectRetina: true
})

onMounted(async () => {
  const token = localStorage.getItem('token')
  const userId = localStorage.getItem('userId')
  isLoggedIn.value = !!(token && userId)

  const keyword = route.query.keyword || ''
  try {
    const res = await axios.get('/api/books/search', {
      params: { keyword, page: 0, size: 10 }
    })
    books.value = res.data.content

    if (isLoggedIn.value && userId) {
      for (let book of books.value) {
        try {
          const borrowedRes = await axios.get(`/api/books/${book.bookId}/borrows/table`, {
            params: { userId }
          })
          book.alreadyBorrowed = borrowedRes.data.some(
            (record: any) => record.status === 'borrowed'
          )
        } catch (err) {
          console.error('check borrowed error:', err)
          book.alreadyBorrowed = false
        }
      }
    }
  } catch (err) {
    console.error('Search failed:', err)
  }
})

function getStatus(book: any) {
  if (!isLoggedIn.value) {
    return book.copiesAvailable > 0 ? 'Available' : 'Unavailable'
  }

  if (book.copiesAvailable > 0 && !book.alreadyBorrowed) return 'Available'
  if (book.alreadyBorrowed) return 'Borrowed'
  return 'Reserved'
}


async function borrow(bookId: number) {
  const userId = localStorage.getItem('userId')
  const token = localStorage.getItem('token')
  try {
    await axios.post(`/api/books/${bookId}/borrow`, null, {
      params: { userId },
      headers: { Authorization: `Bearer ${token}` }
    })
    alert('Borrowed successfully!')
    await refreshBookStatus(bookId, userId!, token!)
  } catch (err) {
    console.error('Borrow error:', err)
  }
}

async function returnBook(bookId: number) {
  const userId = localStorage.getItem('userId')
  const token = localStorage.getItem('token')
  try {
    await axios.post(`/api/books/${bookId}/return`, null, {
      params: { userId },
      headers: { Authorization: `Bearer ${token}` }
    })
    alert('Returned successfully!')
    await refreshBookStatus(bookId, userId!, token!)
  } catch (err) {
    console.error('Return error:', err)
  }
}

async function reserve(bookId: number) {
  const userId = localStorage.getItem("userId");
  const token = localStorage.getItem("token");

  try {
    const res = await axios.post(
      "/api/reservations/createReservation",
      { userId, bookId },
      {
        headers: {
          Authorization: `Bearer ${token}`,
          "Content-Type": "application/json"
        }
      }
    );

    if (res.data.success === false) {
      alert(res.data.message || "Reservation failed.");
      return;
    }

    alert("Book reservation successful!");
  } catch (err) {
    console.error("Reserve book error:", err);
    alert("Reservation failed, please try again later.");
  }
}

async function refreshBookStatus(bookId: number, userId: string, token: string) {
  try {
    const bookRes = await axios.get(`/api/books/${bookId}`)
    const borrowedRes = await axios.get(`/api/books/${bookId}/borrows/table`, {
      params: { userId },
      headers: { Authorization: `Bearer ${token}` }
    })
    const book = books.value.find(b => b.bookId === bookId)
    if (book) {
      book.copiesAvailable = bookRes.data.copiesAvailable
      book.alreadyBorrowed = borrowedRes.data.some(
        (record: any) => record.status === 'borrowed'
      )
    }
  } catch (err) {
    console.error('refresh status error:', err)
  }
}
</script>
