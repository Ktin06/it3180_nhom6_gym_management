import { useSyncExternalStore } from 'react'
import { getSessionEpoch } from '../../auth/session-store'
import { trainerApiDetailMessage } from '../trainer/api/trainer-api'
import type { TransferRequest } from './types/membership-changes'

interface TransferReceipt {
  transfer: TransferRequest
  memberCode: string
  packageLabel: string
}

interface Snapshot {
  pending: boolean
  revision: number
  feedback?: { type: 'success' | 'error'; text: string; decisionKey?: string }
  receipt?: TransferReceipt
}

function createActions() {
  let state: Snapshot = { pending: false, revision: 0 }
  const listeners = new Set<() => void>()

  function update(next: Partial<Snapshot>) {
    state = { ...state, ...next }
    for (const listener of listeners) listener()
  }

  return {
    getSnapshot: () => state,
    subscribe(listener: () => void) {
      listeners.add(listener)
      return () => {
        listeners.delete(listener)
      }
    },
    showError(text: string) {
      update({ feedback: { type: 'error', text } })
    },
    async run(
      action: () => Promise<TransferReceipt | void>,
      success: string,
      options?: { decisionKey?: string; transfer?: boolean },
    ) {
      if (state.pending) return false
      update({
        pending: true,
        feedback: undefined,
        ...(options?.transfer && { receipt: undefined }),
      })
      let receipt: TransferReceipt | void
      try {
        receipt = await action()
      } catch (error) {
        update({
          pending: false,
          revision: state.revision + 1,
          feedback: {
            type: 'error',
            text: trainerApiDetailMessage(error),
            decisionKey: options?.decisionKey,
          },
        })
        return false
      }
      update({
        pending: false,
        revision: state.revision + 1,
        ...(receipt ? { receipt } : { feedback: { type: 'success', text: success } }),
      })
      return true
    },
  }
}

// Giữ yêu cầu đang gửi và kết quả khi đổi trang, trong cùng phiên đăng nhập.
let session: { epoch: number; actions: ReturnType<typeof createActions> } | undefined

function actionsForSession() {
  const epoch = getSessionEpoch()
  if (session?.epoch !== epoch) session = { epoch, actions: createActions() }
  return session.actions
}

export function useMembershipChangeActions() {
  const actions = actionsForSession()
  return { actions, ...useSyncExternalStore(actions.subscribe, actions.getSnapshot) }
}
