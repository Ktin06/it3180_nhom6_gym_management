import { AxiosError, AxiosHeaders } from 'axios'
import { describe, expect, it, vi } from 'vitest'
import type { PageResponse } from '../../services/list-types'
import type { MemberSearchResult } from '../checkins/types/checkin'
import type { MemberSummary } from '../members/types/member'
import { searchReceptionMembers } from './reception-booking-api'

const HOME_MEMBER: MemberSummary = {
  id: 47,
  memberCode: 'HV000047',
  fullName: 'Nguyễn Minh Anh',
  phone: '0912345678',
  email: 'minhanh@example.com',
  status: 'ACTIVE',
  homeBranchId: 2,
  hasAvatar: false,
}

const VISITING_RESULT: MemberSearchResult = {
  memberId: 207,
  memberCode: 'HV997371',
  fullName: 'Hội viên QA 374 toàn chuỗi',
  phone: '0999737100',
  hasAvatar: false,
  status: 'ACTIVE',
  isCurrentlyCheckedIn: false,
  memberships: [],
}

function emptyPage(): PageResponse<MemberSummary> {
  return { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }
}

function axiosError(status: number) {
  const err = new AxiosError('Request failed')
  err.response = {
    status,
    data: { detail: 'Lỗi kiểm thử' },
    statusText: 'Error',
    headers: {},
    config: { headers: new AxiosHeaders() },
  }
  return err
}

describe('tìm hội viên đặt lớp hộ liên chi nhánh M-05 (F8/F18)', () => {
  it('TC-F18.7.2-06d: ưu tiên hội viên cùng chi nhánh và chỉ fallback tra cứu liên chi nhánh với mã HV hoặc SĐT đủ 10 số', async () => {
    const searchCheckin = vi.fn().mockResolvedValue(VISITING_RESULT)

    // 1. Có kết quả cùng chi nhánh -> không gọi tra cứu chéo
    const localRows = await searchReceptionMembers('HV000047', {
      listMembers: vi.fn().mockResolvedValue({
        ...emptyPage(),
        content: [HOME_MEMBER],
        totalElements: 1,
        totalPages: 1,
      }),
      searchCheckinMember: searchCheckin,
    })
    expect(localRows).toEqual([HOME_MEMBER])
    expect(searchCheckin).not.toHaveBeenCalled()

    // 2. Tên một phần không ra kết quả -> không gọi tra cứu chéo (AC-F18.7.2-04)
    const partialNameRows = await searchReceptionMembers('Toàn chuỗi', {
      listMembers: vi.fn().mockResolvedValue(emptyPage()),
      searchCheckinMember: searchCheckin,
    })
    expect(partialNameRows).toEqual([])
    expect(searchCheckin).not.toHaveBeenCalled()

    // 3. Mã HV hoặc SĐT không có ở chi nhánh hiện tại -> chuẩn hóa mã HV rồi fallback /checkins/search-member
    const listVisiting = vi.fn().mockResolvedValue(emptyPage())
    const visitingByCode = await searchReceptionMembers(' hv-997371 ', {
      listMembers: listVisiting,
      searchCheckinMember: searchCheckin,
    })
    expect(listVisiting).toHaveBeenCalledWith({ keyword: 'HV997371', page: 0, size: 20 })
    expect(searchCheckin).toHaveBeenCalledWith('HV997371')
    expect(visitingByCode).toEqual([
      {
        id: 207,
        memberCode: 'HV997371',
        fullName: 'Hội viên QA 374 toàn chuỗi',
        phone: '0999737100',
        email: null,
        status: 'ACTIVE',
        homeBranchId: null,
        hasAvatar: false,
        isVisitingMember: true,
      },
    ])

    await searchReceptionMembers('0999.737.100', {
      listMembers: vi.fn().mockResolvedValue(emptyPage()),
      searchCheckinMember: searchCheckin,
    })
    expect(searchCheckin).toHaveBeenLastCalledWith('0999.737.100')

    // 4. Không có hội viên đủ điều kiện toàn chuỗi (404) -> trả rỗng; lỗi máy chủ (500) -> ném lại lỗi
    const notEligible = await searchReceptionMembers('HV997372', {
      listMembers: vi.fn().mockResolvedValue(emptyPage()),
      searchCheckinMember: vi.fn().mockRejectedValue(axiosError(404)),
    })
    expect(notEligible).toEqual([])

    await expect(
      searchReceptionMembers('HV997371', {
        listMembers: vi.fn().mockResolvedValue(emptyPage()),
        searchCheckinMember: vi.fn().mockRejectedValue(axiosError(500)),
      }),
    ).rejects.toBeInstanceOf(AxiosError)
  })

  it('TC-F18.7.2-06e: chuẩn hóa mã HV có khoảng trắng, dấu gạch hoặc dấu chấm trước khi gọi /members để không gắn nhầm nhãn Gói toàn chuỗi', async () => {
    for (const rawInput of ['HV 000047', 'HV-000047', 'hv.000.047']) {
      const listMembers = vi.fn().mockResolvedValue({
        ...emptyPage(),
        content: [HOME_MEMBER],
        totalElements: 1,
        totalPages: 1,
      })
      const searchCheckin = vi.fn()

      const rows = await searchReceptionMembers(rawInput, {
        listMembers,
        searchCheckinMember: searchCheckin,
      })

      expect(listMembers).toHaveBeenCalledWith({ keyword: 'HV000047', page: 0, size: 20 })
      expect(searchCheckin).not.toHaveBeenCalled()
      expect(rows).toEqual([HOME_MEMBER])
      expect(rows[0].isVisitingMember).toBeUndefined()
    }

    // Từ khóa tìm theo tên giữ nguyên dấu cách
    const listByName = vi.fn().mockResolvedValue({
      ...emptyPage(),
      content: [HOME_MEMBER],
      totalElements: 1,
      totalPages: 1,
    })
    await searchReceptionMembers(' Nguyễn Minh Anh ', {
      listMembers: listByName,
      searchCheckinMember: vi.fn(),
    })
    expect(listByName).toHaveBeenCalledWith({ keyword: 'Nguyễn Minh Anh', page: 0, size: 20 })
  })
})
