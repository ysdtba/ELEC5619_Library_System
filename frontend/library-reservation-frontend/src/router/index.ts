import { createRouter, createWebHistory } from 'vue-router'
import Home from '../components/Home.vue'
import BookDetail from '../components/BookDetail.vue'
import Contact from '../components/Contact.vue'
import Register from '../components/Register.vue'
import UserRanking from '../components/UserRanking.vue'
import Login from '../components/Login.vue'
import Profile from '../components/Profile.vue'
import Admin from '../components/Admin.vue'
import SearchResult from '../components/SearchResult.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: Home },
    { path: '/book/:id', name: 'book-detail', component: BookDetail, props: true },
    { path: '/contact', name: 'Contact', component: Contact },
    { path: '/register', name: 'Register', component: Register },
    { path: '/UserRanking', name: 'UserRanking', component: UserRanking },
    { path: '/login', name: 'Login', component: Login },
    { path: '/profile', name: 'Profile', component: Profile },
    { path: '/admin', name: 'Admin', component: Admin },
    { path: '/SearchResult', name: 'SearchResult', component: SearchResult }
  ],
  scrollBehavior() {
    return { top: 0 }
  }
})

export default router
