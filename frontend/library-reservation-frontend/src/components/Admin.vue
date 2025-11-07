<template>
  <div class="min-h-screen flex flex-col bg-gradient-to-br from-gray-950 via-gray-900 to-gray-950 text-white relative overflow-x-hidden">
    <!-- Particle Background -->
    <vue-particles id="tsparticles" :options="particlesOptions" class="fixed inset-0 -z-10" />

    <!-- Top Navigation -->
    <NavBar class="sticky top-0 z-20 border-b border-white/10 backdrop-blur bg-black/20" />

    <!-- Main Container -->
    <div class="flex flex-1 p-6">
      <!-- Glass Card -->
      <div class="flex flex-1 rounded-2xl border border-cyan-400/20 
                  bg-gradient-to-br from-cyan-500/10 to-blue-500/10 backdrop-blur-xl 
                  shadow-2xl shadow-cyan-500/10 overflow-hidden">
        
        <!-- Sidebar -->
        <aside class="w-64 p-6 border-r border-cyan-400/20 bg-white/5 backdrop-blur">
          <h2 class="text-xl font-bold text-cyan-300 mb-6">Admin Panel</h2>
          <nav class="space-y-3">
            <button 
              v-for="tab in tabs" :key="tab.key"
              @click="activeTab = tab.key"
              :class="tabClass(tab.key)"
            >
              {{ tab.icon }} {{ tab.label }}
            </button>
          </nav>
        </aside>

        <!-- Content Area -->
        <main class="flex-1 p-8 overflow-y-auto">
          <h1 class="text-2xl font-bold text-cyan-300 mb-6">{{ tabTitle }}</h1>

          <div v-if="activeTab === 'books'">
            <BookManager />
          </div>
          <div v-if="activeTab === 'reservations'">
            <ReservationManager />
          </div>
          <div v-if="activeTab === 'reviews'">
            <ReviewManager />
          </div>
          <div v-if="activeTab === 'users'">
            <UserManager />
          </div>
          <div v-if="activeTab === 'waiting'">
            <WaitingManager />
          </div>
        </main>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from "vue";
import BookManager from "./BookManager.vue";
import WaitingManager from "./WaitingManager.vue";
import ReviewManager from "./ReviewManager.vue";
import UserManager from "./UserManager.vue";
import ReservationManager from "./ReservationManager.vue";
import NavBar from "./NavBar.vue";

const activeTab = ref("users");
const tabs = [
  { key: "users", label: "User Management" },
  { key: "books", label: "Book Management" },
  { key: "reviews", label: "Review Management" },
  { key: "reservations", label: "Reservation Management" },
  { key: "waiting", label: "WaitingList Management" },
];

const tabTitle = computed(() => {
  return tabs.find(t => t.key === activeTab.value)?.label || "";
});

function tabClass(key) {
  return [
    "w-full text-left px-4 py-3 rounded-lg font-medium transition-all",
    activeTab.value === key
      ? "bg-gradient-to-r from-cyan-500 to-blue-600 text-white shadow-md shadow-cyan-500/30"
      : "bg-white/5 text-gray-300 hover:bg-white/10"
  ];
}

const particlesOptions = {
  background: { color: "transparent" },
  fpsLimit: 60,
  particles: {
    color: { value: "#00ffff" },
    links: { enable: true, color: "#00ffff" },
    move: { enable: true, speed: 1 },
    number: { value: 40 },
    opacity: { value: 0.5 },
    size: { value: 2 }
  }
};
</script>
