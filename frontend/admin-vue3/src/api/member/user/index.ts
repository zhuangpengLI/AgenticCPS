import request from '@/config/axios'

export interface UserVO {
  id?: number
  avatar?: string
  birthday?: number
  createTime?: number
  loginDate?: number
  loginIp?: string
  mark?: string
  mobile?: string
  email?: string
  password?: string
  name?: string
  nickname?: string
  registerIp?: string
  sex?: number
  status?: number
  areaId?: number
  areaName?: string
  tagIds?: number[]
  groupId?: number
  levelId?: number
  levelName?: string | null
  point?: number | null
  totalPoint?: number | null
  experience?: number | null
}

export interface UserLevelUpdateReqVO {
  id: number
  levelId: number
  reason: string
}

export interface UserPointUpdateReqVO {
  id: number
  point: number
}

export type MemberSelectId = number | string
export type MemberSelectUserVO = Omit<UserVO, 'id'> & { id: MemberSelectId }

// 查询会员用户列表
export const getUserPage = async (params) => {
  return await request.get<PageResult<UserVO[]>>({ url: `/member/user/page`, params })
}

// 查询可选择的会员分页
export const getUserSelectPage = async (params: {
  pageNo: number
  pageSize: number
  id?: MemberSelectId
  nickname?: string
}) => {
  return await request.get<PageResult<MemberSelectUserVO[]>>({
    url: '/member/user/select-page',
    params
  })
}

// 根据编号查询已选会员
export const getUserSelectList = async (ids: MemberSelectId[]): Promise<MemberSelectUserVO[]> => {
  if (ids.length === 0) return []
  const rows: MemberSelectUserVO[] = []
  // The existing endpoint accepts at most 100 IDs; never coerce snowflake IDs to numbers.
  const uniqueIds = [...new Set(ids.map(String))]
  for (let index = 0; index < uniqueIds.length; index += 100) {
    rows.push(...(await request.get<MemberSelectUserVO[]>({
      url: '/member/user/list-by-ids',
      params: { ids: uniqueIds.slice(index, index + 100).join(',') }
    })))
  }
  const byId = new Map(rows.map((row) => [String(row.id), row]))
  return ids.map((id) => byId.get(String(id))).filter((row): row is MemberSelectUserVO => !!row)
}

// 查询会员用户详情
export const getUser = async (id: number) => {
  return await request.get<UserVO & { id: number }>({ url: `/member/user/get?id=` + id })
}

// 修改会员用户
export const updateUser = async (data: UserVO) => {
  return await request.put({ url: `/member/user/update`, data })
}

// 修改会员用户等级
export const updateUserLevel = async (data: UserLevelUpdateReqVO) => {
  return await request.put({ url: `/member/user/update-level`, data })
}

// 修改会员用户积分
export const updateUserPoint = async (data: UserPointUpdateReqVO) => {
  return await request.put({ url: `/member/user/update-point`, data })
}

// 修改会员用户密码
export const updateUserPassword = async (data: { id: number; password: string }) => {
  return await request.put({ url: `/member/user/update-password`, data })
}
