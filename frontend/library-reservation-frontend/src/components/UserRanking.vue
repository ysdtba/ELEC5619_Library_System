<template>
  <div class="min-h-screen flex flex-col relative overflow-hidden bg-gradient-to-br from-gray-950 via-gray-900 to-gray-950 text-white">
    <!-- Particle Background -->
    <vue-particles id="tsparticles" :options="particlesOptions" />

    <NavBar />

    <main class="flex-1 relative z-10">
      <div v-if="!isLoggedIn" class="max-w-5xl mx-auto px-4 py-20 text-center">
        <h2 class="text-2xl font-bold text-red-400 mb-4">⚠️ Login Required</h2>
        <p class="text-white/70">You need to log in to access the leaderboard.</p>
      </div>
      <div v-else class="max-w-5xl mx-auto px-4 py-10">
        <!-- Leaderboard Card -->
        <div class="rounded-2xl border border-cyan-400/20 bg-gradient-to-br from-cyan-500/10 to-blue-500/10 backdrop-blur-xl p-6 shadow-xl shadow-cyan-500/10 relative">
          <!-- Title and description -->
          <h1 class="text-3xl font-bold text-blue-200 mb-2 tracking-wide">POINTS RANKING</h1>
          <p class="text-white/70 mb-6">
            Earn points by borrowing books, returning them on time, writing reviews, and more.
          </p>

          <!-- My points and ranking -->
          <div class="flex flex-wrap gap-4 mb-6">
            <div class="flex-1 rounded-lg bg-white/10 p-3 text-lg font-semibold">
              Your Points: {{ myPoints }}
            </div>
            <div class="flex-1 rounded-lg bg-white/10 p-3 text-lg font-semibold">
              Ranking: #{{ myRank }}
            </div>
          </div>

          <!-- Filter and search -->
          <div class="flex flex-wrap items-center gap-3 mb-6">
            <button
              v-for="btn in filters"
              :key="btn"
              @click="() => { activeFilter = btn; fetchRanking() }"
              :class="[
                'px-4 py-2 rounded-lg text-sm font-medium transition-all',
                activeFilter === btn
                  ? 'bg-cyan-600 text-white shadow-md shadow-cyan-500/30'
                  : 'bg-white/10 text-white/70 hover:bg-white/20'
              ]"
            >
              {{ btn }}
            </button>
            <!-- Search -->
            <div class="flex items-center gap-2 ml-auto">
              <input
                v-model="searchQuery"
                placeholder="Search user"
                class="px-3 py-2 rounded-md bg-white/10 border border-white/20 text-white placeholder-white/40"
              />
              <button
                @click="doSearch"
                class="px-4 py-2 rounded-lg bg-cyan-600 hover:bg-cyan-700 text-white font-semibold shadow-md shadow-cyan-500/30 transition-all"
              >
                Search
              </button>
              <button
                @click="clearSearch"
                class="px-4 py-2 rounded-lg bg-gray-600 hover:bg-gray-700 text-white font-semibold shadow-md shadow-gray-500/30 transition-all"
              >
                Clear
              </button>
            </div>

          </div>

          <!-- Ranking Table -->
          <div class="overflow-x-auto rounded-lg border border-white/20">
            <table class="w-full text-left border-collapse">
              <thead class="bg-white/10 text-white/80">
                <tr>
                  <th v-if="!isSearchMode" class="px-4 py-3">#</th>
                  <th class="px-4 py-3">User</th>
                  <th class="px-4 py-3">Points</th>
                  <th class="px-4 py-3">Level</th>
                  <th class="px-4 py-3">Recent Activity</th>
                  <th class="px-4 py-3">Badge</th>
                </tr>
              </thead>

              <tbody>
                <tr
                  v-for="(user, index) in filteredUsers"
                  :key="user.username"
                  class="border-t border-white/10 hover:bg-white/5"
                >
                 
                  <td v-if="!isSearchMode" class="px-4 py-3 font-semibold flex items-center gap-2">
                    <span v-if="index === 0 && page === 1">🥇</span>
                    <span v-else-if="index === 1 && page === 1">🥈</span>
                    <span v-else-if="index === 2 && page === 1">🥉</span>
                    <span v-else>{{ (page - 1) * size + index + 1 }}</span>
                  </td>

                  <td class="px-4 py-3">{{ user.username }}</td>
                  <td class="px-4 py-3">{{ user.activityScore }}</td>
                  <td class="px-4 py-3">{{ getLevel(user.activityScore) }}</td>
                  <td class="px-4 py-3">{{ formatRelativeTime(user.pointsUpdatedAt) }}</td>
                  <td class="px-4 py-3">
                    <span>{{ getBadge(user.activityScore) }}</span>
                  </td>
                </tr>
              </tbody>

            </table>
          </div>

          <!-- Pagination -->
          <div class="flex justify-between items-center mt-4">
            <button
              @click="prevPage"
              :disabled="page === 1"
              class="px-4 py-2 rounded-lg bg-white/10 hover:bg-white/20 disabled:opacity-50"
            >
              ⬅ Previous
            </button>
            <button
              @click="nextPage"
              :disabled="!hasMore"
              class="px-4 py-2 rounded-lg bg-white/10 hover:bg-white/20 disabled:opacity-50"
            >
              Next ➡
            </button>
          </div>

          <!-- Right prompt card -->
          <div class="mt-6 rounded-lg bg-white/10 p-4">
            <h2 class="text-lg font-semibold mb-2">How to earn points?</h2>
            <ul class="list-disc list-inside text-white/70 space-y-1">
              <li>Returning books</li>
              <li>Post friendly comments</li>
              <li>Borrow books promptly after reservation</li>
            </ul>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import axios from 'axios'
import NavBar from './NavBar.vue'

const token = localStorage.getItem("token")
const currentUser = localStorage.getItem("username")
const isLoggedIn = ref(!!token && !!currentUser)

const myPoints = ref<number | string>('-')
const myRank = ref<number | string>('-')

const filters = ['All time', 'This month']
const activeFilter = ref('All time')
const searchQuery = ref('')
const filteredUsers = ref<any[]>([])

const users = ref<any[]>([])
const page = ref(1)
const size = ref(10)
const hasMore = ref(true)

const fetchMyRank = async () => {
  try {
    const token = localStorage.getItem("token")
    const res = await axios.get('/api/user-rank', {
      params: { username: currentUser },
      headers: { Authorization: `Bearer ${token}` }
    })
    myPoints.value = res.data.myPoints
    myRank.value = res.data.myRank
  } catch (err) {
    console.error('fetch my rank failed:', err)
  }
}

const isSearchMode = ref(false)

const doSearch = async () => {
  if (!searchQuery.value) {
    fetchRanking()
    return
  }
  try {
    const token = localStorage.getItem("token")
    const res = await axios.get('/api/user-rank', {
      params: { username: searchQuery.value },
      headers: { Authorization: `Bearer ${token}` }
    })

    const user = {
      username: res.data.username,
      activityScore: res.data.myPoints,
      pointsUpdatedAt: res.data.pointsUpdatedAt
    }

    filteredUsers.value = [user]
    hasMore.value = false
    isSearchMode.value = true
  } catch (err) {
    console.error('search user failed:', err)
    filteredUsers.value = []
  }
}

const fetchRanking = async () => {
  try {
    const token = localStorage.getItem("token")
    const params: any = { 
      page: page.value, 
      size: size.value,
      filterBy: activeFilter.value === 'This month' ? 'month' : 'all'
    }

    const res = await axios.get('/api/ranking', {
      params,
      headers: { Authorization: `Bearer ${token}` }
    })
    users.value = res.data.content
    filteredUsers.value = res.data.content
    hasMore.value = res.data.content.length === size.value
    isSearchMode.value = false
  } catch (err) {
    console.error('fetch ranking failed:', err)
  }
}


const prevPage = () => {
  if (page.value > 1) {
    page.value--
    fetchRanking()
  }
}

const nextPage = () => {
  if (hasMore.value) {
    page.value++
    fetchRanking()
  }
}

onMounted(() => {
  if (isLoggedIn.value) {
    fetchRanking()
    fetchMyRank()
  }
})


const getLevel = (points: number) => {
  if (points < 50) return 'Bronze'
  if (points < 100) return 'Silver'
  if (points < 200) return 'Gold'
  if (points < 500) return 'Platinum'
  if (points < 1000) return 'Diamond'
  return 'Master'
}

const getBadge = (points: number) => {
  if (points < 50) return '🥉'
  if (points < 100) return '🥈'
  if (points < 200) return '🥇'
  if (points < 500) return '💎'
  if (points < 1000) return '🔷'
  return '👑'
}

const clearSearch = () => {
  searchQuery.value = ''
  fetchRanking()
}


const formatRelativeTime = (dateStr: string) => {
  const date = new Date(dateStr.replace(' ', 'T'))
  const now = new Date()
  const diff = Math.floor((now.getTime() - date.getTime()) / 1000) 

  if (diff < 60) return `${diff} seconds ago`
  if (diff < 3600) return `${Math.floor(diff / 60)} minutes ago`
  if (diff < 86400) return `${Math.floor(diff / 3600)} hours ago`
  if (diff < 2592000) return `${Math.floor(diff / 86400)} days ago`
  if (diff < 31104000) return `${Math.floor(diff / 2592000)} months ago`
  return `${Math.floor(diff / 31104000)} years ago`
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

</script>
