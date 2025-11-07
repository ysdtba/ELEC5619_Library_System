<template>
  <div class="min-h-screen flex flex-col relative overflow-hidden bg-gradient-to-br from-gray-950 via-gray-900 to-gray-950 text-white">
    <!-- Particle Background -->
    <vue-particles id="tsparticles" :options="particlesOptions" />

    <NavBar />

    <main class="flex-1 relative z-10">
      <div class="max-w-6xl mx-auto px-4 py-10">
        <!-- Book Card -->
        <div :class="cardClass" v-if="book">
          <!-- Back -->
          <button
            @click="goHome"
            class="absolute top-4 right-4 px-4 py-2 rounded-lg bg-gradient-to-r from-gray-700 to-gray-800 hover:from-cyan-500 hover:to-blue-600 text-white text-sm font-semibold shadow-md shadow-cyan-500/30 transition-all"
          >
            ← Back
          </button>

          <!-- Book Information -->
          <div class="flex flex-col md:flex-row gap-6">
            <div class="w-40 h-56 bg-white/10 border border-white/20 rounded-lg flex items-center justify-center text-white/60">
              Cover
            </div>

            <div class="flex-1 flex flex-col gap-3">
              <h1 class="text-3xl font-bold">{{ book.title }}</h1>
              <div class="text-lg text-white/80">{{ book.author }}</div>
              <div class="text-sm text-white/60">
                <span v-if="book.isbn">ISBN: {{ book.isbn }}</span>
                <span v-if="book.publisher" class="ml-4">Publisher: {{ book.publisher }}</span>
              </div>

              <div
                :class="book.copiesAvailable ? 'text-green-400' : 'text-red-400'"
                class="font-semibold"
              >
                {{ book.copiesAvailable > 0 ? 'Available' : 'Unavailable' }}
              </div>

              <!-- Button area -->
              <div class="flex gap-4 mt-2">
                <!-- If you are not logged in, a prompt will be displayed -->
                <div v-if="!isLoggedIn" class="text-sm text-red-400">
                  ⚠️ Please log in before you can borrow, return or reserve books.
                </div>

                <!-- Display button for logged in users -->
                <template v-else>
                  <!-- Borrow button -->
                  <button
                    v-if="book.copiesAvailable > 0 && !alreadyBorrowed"
                    @click="borrowBook"
                    class="px-6 py-2 rounded-lg bg-cyan-600 hover:bg-cyan-700 text-white font-semibold shadow-md shadow-cyan-500/30 transition-all"
                  >
                    Borrow
                  </button>

                  <!-- Already borrowed -->
                  <button
                    v-if="alreadyBorrowed"
                    disabled
                    class="px-6 py-2 rounded-lg bg-gray-600 text-white font-semibold opacity-60 cursor-not-allowed"
                  >
                    Already borrowed
                  </button>

                  <!-- Return button -->
                  <button
                    v-if="alreadyBorrowed"
                    @click="returnBook"
                    class="px-6 py-2 rounded-lg bg-blue-600 hover:bg-blue-700 text-white font-semibold shadow-md shadow-blue-500/30 transition-all"
                  >
                    Return
                  </button>

                  <!-- Reserve button -->
                  <button
                    v-if="book.copiesAvailable === 0 && !alreadyBorrowed"
                    @click="reserveBook"
                    class="px-6 py-2 rounded-lg border border-white/20 hover:bg-cyan-700 text-white font-medium transition-all"
                  >
                    Reserve
                  </button>
                </template>
              </div>
            </div>
          </div>

          <!-- Book Description -->
          <div class="mt-8">
            <h2 class="text-xl font-semibold mb-2">Description</h2>
            <p class="text-white/70">
              {{ book.description || 'No description available.' }}
            </p>
          </div>

          <!-- Comments -->
          <div class="mt-8">
            <h2 class="text-xl font-semibold mb-4">Reviews</h2>
            <div v-if="reviews.length === 0" class="text-white/60">
              No reviews yet...
            </div>

            <ReviewItem
              v-for="review in reviews"
              :key="review.reviewId"
              :review="review"
              :isLoggedIn="isLoggedIn"
              :replyingTo="replyingTo"
              @submit-review="submitReview"
              @update:replyingTo="replyingTo = $event"
            />
          </div>

          <!-- Write a review -->
          <div class="mt-8 border border-white/20 rounded-lg p-4">
            <h2 class="text-lg font-semibold mb-2">Write a review</h2>

            <!-- Prompt when not logged in -->
            <div v-if="!isLoggedIn" class="text-red-400 text-sm">
              ⚠️ Please log in to post a comment.
            </div>

            <!-- Logged in form -->
            <template v-else>
              <StarRating v-model="newReview.rating" :max="5" :showText="true" />
              <textarea
                v-model="newReview.comment"
                class="w-full p-2 rounded-md bg-white/10 border border-white/20 text-white mt-2"
                placeholder="Write review"
              ></textarea>
              <button
                @click="submitReview()"
                class="mt-2 px-4 py-2 rounded-lg bg-cyan-600 hover:bg-cyan-700 text-white font-semibold shadow-md shadow-cyan-500/30 transition-all"
              >
                Submit
              </button>
            </template>
          </div>
        </div>

        <!-- Loading -->
        <div v-else class="text-center text-white/60 py-20">
          Loading book details...
        </div>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import NavBar from './NavBar.vue'
import StarRating from './StarRating.vue'
import { useRouter, useRoute } from 'vue-router'
import axios from 'axios'
import ReviewItem from './ReviewItem.vue'

const router = useRouter()
const route = useRoute()

const alreadyBorrowed = ref(false)

function goHome() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push({ name: 'home' })
  }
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

const book = ref<any | null>(null)
const reviews = ref<any[]>([])
const replyingTo = ref<number | null>(null)

const newReview = ref({
  rating: 0,
  comment: ''
})

function buildReviewTree(reviewsFlat: any[]) {
  const map: Record<number, any> = {}
  const roots: any[] = []

  reviewsFlat.forEach(r => {
    map[r.reviewId] = { 
      ...r, 
      replies: [],       
      showReplies: false 
    }
  })

  reviewsFlat.forEach(r => {
    if (r.parentReviewId) {
      map[r.parentReviewId]?.replies.push(map[r.reviewId])
    } else {
      roots.push(map[r.reviewId])
    }
  })

  return roots
}
 
async function fetchBookDetails() {
  const id = route.params.id
  try {
    const [bookRes, reviewsRes, borrowedRes] = await Promise.all([
      axios.get(`/api/books/${id}`),
      axios.get(`/api/books/${id}/reviews`),
      axios.get(`/api/books/${id}/borrows/table`, {
        params: { userId: localStorage.getItem("userId") }
      })
    ])

    book.value = bookRes.data
    reviews.value = buildReviewTree(reviewsRes.data || [])

    alreadyBorrowed.value = borrowedRes.data.some(
      (record: any) => record.status === "borrowed"
    )
  } catch (err) {
    console.error("fetchBookDetails error:", err)
  }
}

const isLoggedIn = ref(false)

onMounted(async () => {
  const token = localStorage.getItem("token")
  const userId = localStorage.getItem("userId")

  if (token && userId) {
    isLoggedIn.value = true
    await fetchBookDetails()
  } else {
    isLoggedIn.value = false
    try {
      const [bookRes, reviewsRes] = await Promise.all([
        axios.get(`/api/books/${route.params.id}`),
        axios.get(`/api/books/${route.params.id}/reviews`)
      ])
      book.value = bookRes.data
      reviews.value = buildReviewTree(reviewsRes.data || [])
    } catch (err) {
      console.error("fetch book/reviews error:", err)
    }
  }
})

async function borrowBook() {
  const id = route.params.id

  const userId = localStorage.getItem("userId")
  const token = localStorage.getItem("token")

  if (!token || !userId) {
    alert("Please log in before borrowing a book.")
    router.push({ name: "Login" }) 
    return
  }

  try {
    await axios.post(`/api/books/${id}/borrow`,
      null, 
      {
        params: { userId }, 
        headers: {
          Authorization: `Bearer ${token}`
        }
      })
    alert("Borrowed successfully!")
    await fetchBookDetails() 
  } catch (err) {
    console.error("Borrow book error:", err)
    alert("Borrow failed, please try again later.")
  }
}

async function returnBook() {
  const id = route.params.id
  try {
    const userId = localStorage.getItem("userId")
    const token = localStorage.getItem("token")

    await axios.post(`/api/books/${id}/return`,
      null, 
      {
        params: { userId }, 
        headers: {
          Authorization: `Bearer ${token}`
        }
      })
    alert("Returned successfully!")
    await fetchBookDetails() 
  } catch (err) {
    console.error("Return book error:", err)
    alert("Return failed, please try again later.")
  }
}

async function reserveBook() {
  const bookId = route.params.id;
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
    await fetchBookDetails();
  } catch (err) {
    console.error("Reserve book error:", err);
    alert("Reservation failed, please try again later.");
  }
}


async function submitReview(payload?: { parentId?: number, draft?: { rating: number, comment: string } }) {
  const parentId = payload?.parentId
  const rating = payload?.draft?.rating ?? newReview.value.rating
  const comment = payload?.draft?.comment ?? newReview.value.comment

  if (!comment) {
    alert('Please add a comment.')
    return
  }
  if (!parentId && rating === 0) {
    alert('Please add a rating for main review.')
    return
  }

  const id = route.params.id
  const token = localStorage.getItem("token")

  try {
    const body: any = {
      reviewText: comment,
      parentReviewId: parentId || null
    }

    if (!parentId) {
      body.rating = rating
    }

    await axios.post(
      `/api/books/${id}/reviews`,
      body,
      { headers: { Authorization: `Bearer ${token}` } }
    )

    alert(parentId ? "Reply submitted! Pending admin approval." : "Review submitted! Pending admin approval.")
    await fetchBookDetails()

    if (!parentId) {
      newReview.value.rating = 0
      newReview.value.comment = ''
    }
    replyingTo.value = null
  } catch (err) {
    console.error('Submit review error:', err)
    alert('Submission failed, please try again later.')
  }
}



const cardVariants = [
  'rounded-2xl border border-cyan-400/20 bg-gradient-to-br from-cyan-500/10 to-blue-500/10 backdrop-blur-xl p-6 shadow-xl shadow-cyan-500/10 relative',
  'rounded-2xl border border-cyan-400/20 bg-gradient-to-br from-blue-500/10 to-purple-500/10 backdrop-blur-xl p-6 shadow-xl shadow-blue-500/10 hover:shadow-blue-400/20 transition-all relative'
]

const cardClass = cardVariants[Math.floor(Math.random() * cardVariants.length)]
</script>
