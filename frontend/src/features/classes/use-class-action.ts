import { useRef, useState } from 'react'
import { trainerApiDetailMessage } from '../trainer/api/trainer-api'

export interface ActionFeedback {
  type: 'success' | 'error'
  text: string
}

/** Một thao tác ghi tại một thời điểm; lỗi hiện nguyên câu tiếng Việt của API. */
export function useClassAction(onSettled?: () => void) {
  const running = useRef(false)
  const [pending, setPending] = useState(false)
  const [feedback, setFeedback] = useState<ActionFeedback>()

  async function run(action: () => Promise<void>, success: string) {
    if (running.current) return false
    running.current = true
    setPending(true)
    setFeedback(undefined)
    try {
      await action()
      setFeedback({ type: 'success', text: success })
      return true
    } catch (error) {
      setFeedback({ type: 'error', text: trainerApiDetailMessage(error) })
      return false
    } finally {
      running.current = false
      setPending(false)
      onSettled?.()
    }
  }

  return { pending, feedback, run }
}
