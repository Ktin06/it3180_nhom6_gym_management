export const dayOptions = [1, 2, 3, 4, 5, 6, 7].map((value) => ({
  value,
  label: value === 7 ? 'Chủ nhật' : `Thứ ${value + 1}`,
}))
