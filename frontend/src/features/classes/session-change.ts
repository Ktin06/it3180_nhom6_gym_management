export type SessionChange = 'time' | 'room' | 'capacity'

export const changeTitles: Record<SessionChange, string> = {
  time: 'Đổi giờ',
  room: 'Đổi phòng',
  capacity: 'Sửa sức chứa',
}
