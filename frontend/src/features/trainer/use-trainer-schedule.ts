import { useCallback, useEffect, useEffectEvent, useState } from 'react'
import { useRemoteQuery } from '../../services/use-remote-query'
import { onTrainerDataChanged, type TrainerDataTopic } from './trainer-actions'
import type { TrainerScheduleQuery, TrainerScheduleResponse } from './types/trainer'

/** Lịch kèm mốc `revision` của sổ thao tác lúc bắt đầu tải, để biết lịch này đã phản ánh thao tác nào. */
export interface LoadedSchedule {
  revision: number
  schedule: TrainerScheduleResponse
}

interface ScheduleSource {
  getSchedule(query?: TrainerScheduleQuery): Promise<TrainerScheduleResponse>
}

interface ActionRevision {
  getSnapshot(): { revision: number }
}

/**
 * Tải lịch của huấn luyện viên và tự tải lại khi một thao tác thuộc `topics` vừa kết thúc, kể cả thao tác bắt đầu
 * từ một màn đã bị gỡ.
 */
export function useTrainerSchedule<Q extends TrainerScheduleQuery | undefined>(
  api: ScheduleSource,
  initialQuery: Q,
  actions: ActionRevision,
  topics: readonly TrainerDataTopic[],
) {
  const load = useCallback(
    async (query: Q): Promise<LoadedSchedule> => {
      // Lấy mốc trước khi gửi: thao tác kết thúc trong lúc chờ sẽ có mốc lớn hơn, nên lịch này bị coi là cũ.
      const revision = actions.getSnapshot().revision
      return { revision, schedule: await api.getSchedule(query) }
    },
    [api, actions],
  )
  const remote = useRemoteQuery(load, initialQuery)

  const [kept, setKept] = useState<{ query: Q; loaded: LoadedSchedule }>()
  if (remote.data && remote.data !== kept?.loaded) {
    setKept({ query: remote.query, loaded: remote.data })
  }

  const reloadOnChange = useEffectEvent(remote.reload)
  useEffect(() => onTrainerDataChanged(topics, () => reloadOnChange()), [topics])

  return {
    query: remote.query,
    changeQuery: remote.changeQuery,
    reload: remote.reload,
    loading: remote.loading,
    error: remote.error,
    /** Kết quả của lần tải hiện tại; chưa có khi đang tải hoặc lần tải đó lỗi. */
    current: remote.data,
    /**
     * Như `current`, nhưng khi tải lại cùng bộ lọc (kể cả khi lần tải lại lỗi) thì giữ kết quả gần nhất, để phần đang
     * mở trên danh sách không bị gỡ khỏi màn. Đổi bộ lọc thì không giữ.
     */
    shown:
      remote.data ?? (kept !== undefined && kept.query === remote.query ? kept.loaded : undefined),
  }
}
