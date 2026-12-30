export type Course = { id: string; title: string; pages: number }
export type Answer = { found: boolean; text: string | null; sources: { page: number; text: string }[] }
export type Question = { question: string; choices: string[]; correctChoice: number; page: number }

async function send<T>(path: string, options?: RequestInit): Promise<T> {
  const response = await fetch(path, options)
  if (response.status === 401) throw new Error('Wrong teacher password')
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    throw new Error(problem?.detail ?? 'The server is not answering')
  }
  return response.status === 204 ? (undefined as T) : response.json()
}

const teacher = (password: string) => {
  const bytes = new TextEncoder().encode(`teacher:${password}`)
  return { Authorization: `Basic ${btoa(String.fromCharCode(...bytes))}` }
}

export const listCourses = () => send<Course[]>('/api/courses')

export function addCourse(title: string, file: File, password: string) {
  const body = new FormData()
  body.append('title', title)
  body.append('file', file)
  return send<Course>('/api/courses', { method: 'POST', headers: teacher(password), body })
}

export const ask = (courseId: string, question: string) =>
  send<Answer>(`/api/courses/${courseId}/questions`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ question }),
  })

export const createQuiz = (courseId: string) =>
  send<{ questions: Question[] }>(`/api/courses/${courseId}/quiz?count=5`, { method: 'POST' })
