<template>
  <div class="flex items-center">
    <div
      v-for="n in max"
      :key="n"
      class="relative w-8 h-8 select-none"
      :class="{ 'cursor-pointer': !props.readonly }"
      @mousemove="!props.readonly && onHover($event, n)"
      @mouseleave="!props.readonly && (hoverRating = 0)"
      @click="!props.readonly && setRating($event, n)"
    >
      <!-- Gray background star -->
      <svg
        xmlns="http://www.w3.org/2000/svg"
        viewBox="0 0 24 24"
        class="absolute inset-0 w-8 h-8 text-white/30"
      >
        <path
          d="M12 .587l3.668 7.431 8.2 1.192-5.934 5.782 
             1.402 8.175L12 18.896l-7.336 3.861 
             1.402-8.175L.132 9.21l8.2-1.192z"
          fill="currentColor"
        />
      </svg>

      <!-- Highlight Star -->
      <svg
        xmlns="http://www.w3.org/2000/svg"
        viewBox="0 0 24 24"
        class="absolute inset-0 w-8 h-8 text-yellow-400"
      >
        <defs>
          <linearGradient :id="'starGradient' + n + '_' + _uid" x1="0%" y1="0%" x2="100%" y2="0%">
            <stop offset="0%" stop-color="currentColor" />
            <stop :offset="getFillPercent(n) + '%'" stop-color="currentColor" />
            <stop :offset="getFillPercent(n) + '%'" stop-color="transparent" />
            <stop offset="100%" stop-color="transparent" />
          </linearGradient>
        </defs>
        <path
          d="M12 .587l3.668 7.431 8.2 1.192-5.934 5.782 
             1.402 8.175L12 18.896l-7.336 3.861 
             1.402-8.175L.132 9.21l8.2-1.192z"
          :fill="'url(#starGradient' + n + '_' + _uid + ')'"
        />
      </svg>
    </div>

    <span v-if="props.showText" class="ml-2 text-sm text-white/60">
      {{ displayRating.toFixed(1) }} / {{ max }}
    </span>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, getCurrentInstance } from "vue"

const props = defineProps<{
  modelValue: number
  max?: number
  showText?: boolean
  readonly?: boolean
}>()

const emit = defineEmits<{
  (e: "update:modelValue", value: number): void
}>()

const hoverRating = ref(0)
const max = props.max || 5

const { uid: _uid } = getCurrentInstance()!

const displayRating = computed(() => {
  if (props.readonly) {
    return props.modelValue
  }
  return hoverRating.value || props.modelValue
})

function onHover(e: MouseEvent, starIndex: number) {
  const { offsetX, currentTarget } = e as any
  const width = (currentTarget as HTMLElement).clientWidth
  const half = offsetX < width / 2 ? 0.5 : 1
  hoverRating.value = starIndex - 1 + half
}

function setRating(e: MouseEvent, starIndex: number) {
  const { offsetX, currentTarget } = e as any
  const width = (currentTarget as HTMLElement).clientWidth
  const half = offsetX < width / 2 ? 0.5 : 1
  const newRating = starIndex - 1 + half
  emit("update:modelValue", newRating)
}

function getFillPercent(starIndex: number) {
  const rating = displayRating.value
  if (rating >= starIndex) return 100
  if (rating >= starIndex - 0.5) return 50
  return 0
}
</script>
