import { SkillApi, type SkillVO } from '@/api/ai/skill'

/** Adapt media creation to the existing reviewed/versioned skill catalog. */
export const getDramaSkillOptions = async (): Promise<SkillVO[]> => {
  const result: SkillVO[] = []
  for (let pageNo = 1; ; pageNo++) {
    const page = await SkillApi.getPage({ pageNo, pageSize: 100, status: 0 })
    const list: SkillVO[] = page.list ?? []
    result.push(...list)
    if (list.length < 100 || result.length >= page.total) break
  }
  return result.filter((skill) => skill.status === 0 && skill.publishStatus === 'PUBLISHED')
}
