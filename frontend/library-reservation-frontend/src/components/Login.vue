<template>
  <div class="min-h-screen flex flex-col relative overflow-hidden bg-gradient-to-br from-gray-950 via-gray-900 to-gray-950 text-white">

    <vue-particles id="tsparticles" :options="particlesOptions" />

    <NavBar />

    <main class="flex-1 flex items-center justify-center relative z-10 px-4">
      <div class="w-full max-w-md rounded-2xl border border-cyan-400/20 bg-gradient-to-br from-cyan-500/10 to-blue-500/10 backdrop-blur-xl p-8 shadow-xl shadow-cyan-500/10">

        <h1 class="text-2xl font-bold text-center text-cyan-300 mb-6">Login</h1>

        <form @submit.prevent="login" class="space-y-4">
          <!-- Email -->
          <div>
            <label class="block text-sm mb-1 text-white/70">Email</label>
            <input
              v-model="email"
              type="email"
              placeholder="Enter your email"
              class="w-full rounded-lg border border-cyan-400/30 bg-white/5 text-white placeholder:text-white/50 px-4 py-3 focus:outline-none focus:ring-2 focus:ring-cyan-500 focus:border-cyan-500 backdrop-blur"
              required
            />
          </div>

          <!-- Password -->
          <div>
            <label class="block text-sm mb-1 text-white/70">Password</label>
            <input
              v-model="password"
              type="password"
              placeholder="Enter your password"
              class="w-full rounded-lg border border-cyan-400/30 bg-white/5 text-white placeholder:text-white/50 px-4 py-3 focus:outline-none focus:ring-2 focus:ring-cyan-500 focus:border-cyan-500 backdrop-blur"
              required
            />
          </div>

          <button
            type="submit"
            class="w-full mt-4 px-6 py-3 rounded-lg bg-gradient-to-r from-cyan-500 to-blue-600 hover:from-cyan-400 hover:to-blue-500 text-white font-semibold shadow-md shadow-cyan-500/30 transition-all"
          >
            Login
          </button>
        </form>

        <p class="text-sm text-center text-white/60 mt-6">
          Don’t have an account?
          <button @click="goRegister" class="text-cyan-400 hover:underline">Register here</button>
        </p>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref } from "vue";
import { useRouter } from "vue-router";
import axios from "axios";
import NavBar from "./NavBar.vue";

const email = ref("");
const password = ref("");
const router = useRouter();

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

const login = async () => {
  try {
    const res = await axios.post("http://localhost:8080/api/auth/login", {
      email: email.value,
      password: password.value,
    });

    localStorage.setItem("token", res.data.token);
    localStorage.setItem("userId", res.data.userId);
    localStorage.setItem("username", res.data.username);
    localStorage.setItem("role", res.data.role);

    if (res.data.role === "Librarian") {
      router.push("/admin");
    } else {
      router.push("/profile");
    }

  } catch (error) {
    if (error.response) {
      if (error.response.status === 403) {
        alert("Your account has been banned. Please contact the administrator.");
      } else if (error.response.status === 401) {
        alert("Invalid email or password. Please try again.");
      } else {
        alert("Login failed: " + (error.response.data?.message || "Unknown error"));
      }
    } else {
      alert("Network error. Please check your connection.");
    }
  }
};


const goRegister = () => {
  router.push("/register");
};
</script>