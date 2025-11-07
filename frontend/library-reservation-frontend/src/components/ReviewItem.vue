<!-- ReviewItem.vue -->
<template>
  <div class="mb-4 pb-4 border-b border-white/10">
    <!-- Comment content -->
    <div class="flex items-center gap-2">
      <span class="font-semibold">{{ review.username }}</span>
      <StarRating v-if="!review.parentReviewId" :modelValue="review.rating" :max="5" :readonly="true" />
      <span class="text-white/50 text-sm">{{ new Date(review.createdAt).toLocaleString() }}</span>
    </div>
    <p class="text-white/80">{{ review.content }}</p>

    <!-- Reply/Expand button -->
    <div class="flex justify-between items-center mt-2">
      <button
        v-if="isLoggedIn"
        @click="toggleReply"
        class="text-sm text-cyan-400 hover:underline"
      >
        {{ replyingTo === review.reviewId ? 'Cancel' : 'Reply' }}
      </button>

      <button
        v-if="review.replies && review.replies.length > 0"
        @click="review.showReplies = !review.showReplies"
        class="text-sm text-cyan-400 hover:underline"
      >
        {{ review.showReplies ? 'Hide replies' : 'Show replies (' + review.replies.length + ')' }}
      </button>
    </div>

    <!-- Reply form -->
    <div v-if="replyingTo === review.reviewId" class="mt-2 pl-6 border-l border-white/20">
      <textarea
        v-model="replyDraft.comment"
        class="w-full p-2 rounded-md bg-white/10 border border-white/20 text-white mt-2"
        placeholder="Write a reply"
      ></textarea>
      <button
        @click="submitReply"
        class="mt-2 px-4 py-2 rounded-lg bg-cyan-600 hover:bg-cyan-700 text-white font-semibold shadow-md shadow-cyan-500/30 transition-all"
      >
        Submit Reply
      </button>
    </div>

    <!-- Sub-comment recursion -->
    <div v-if="review.showReplies" class="ml-6 mt-2 border-l border-white/20 pl-4">
      <ReviewItem
        v-for="child in review.replies"
        :key="child.reviewId"
        :review="child"
        :isLoggedIn="isLoggedIn"
        :replyingTo="replyingTo"
        @submit-review="$emit('submit-review', $event)"
        @update:replyingTo="$emit('update:replyingTo', $event)"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import StarRating from './StarRating.vue'

const props = defineProps<{
  review: any,
  isLoggedIn: boolean,
  replyingTo: number | null
}>()

const emit = defineEmits(['submit-review', 'update:replyingTo'])

const replyDraft = ref({
  rating: 0,
  comment: ''
})

function toggleReply() {
  if (props.replyingTo === props.review.reviewId) {
    emit('update:replyingTo', null)
  } else {
    emit('update:replyingTo', props.review.reviewId)
  }
}

function submitReply() {
  emit('submit-review', { parentId: props.review.reviewId, draft: replyDraft.value })
  
  replyDraft.value = { rating: 0, comment: '' }
  emit('update:replyingTo', null)
}
</script>
