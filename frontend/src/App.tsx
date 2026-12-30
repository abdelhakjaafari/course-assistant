import { useEffect, useState, type FormEvent } from 'react'
import { addCourse, ask, createQuiz, listCourses, type Answer, type Course, type Question } from './api'

const message = (error: unknown) => (error instanceof Error ? error.message : 'Something went wrong')

export default function App() {
  const [courses, setCourses] = useState<Course[]>([])
  const [selected, setSelected] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    listCourses()
      .then((found) => {
        setCourses(found)
        setSelected(found[0]?.id ?? '')
      })
      .catch((e) => setError(message(e)))
  }, [])

  return (
    <main>
      <h1>Course assistant</h1>
      <p>Ask a question about a course. Every answer shows the page it comes from.</p>
      {error && <p role="alert">{error}</p>}
      {courses.length > 0 ? (
        <>
          <label>
            Course
            <select value={selected} onChange={(e) => setSelected(e.target.value)}>
              {courses.map((course) => (
                <option key={course.id} value={course.id}>
                  {course.title} ({course.pages} pages)
                </option>
              ))}
            </select>
          </label>
          <Ask key={`ask-${selected}`} courseId={selected} />
          <Quiz key={`quiz-${selected}`} courseId={selected} />
        </>
      ) : (
        <p>No course yet. A teacher can add the first one below.</p>
      )}
      <AddCourse
        onAdded={(course) => {
          setCourses((all) => [course, ...all])
          setSelected(course.id)
        }}
      />
    </main>
  )
}

function Ask({ courseId }: { courseId: string }) {
  const [question, setQuestion] = useState('')
  const [answer, setAnswer] = useState<Answer>()
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError('')
    setAnswer(undefined)
    try {
      setAnswer(await ask(courseId, question))
    } catch (e) {
      setError(message(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section>
      <h2>Ask a question</h2>
      <form onSubmit={submit}>
        <label>
          Your question
          <textarea required maxLength={500} rows={3} value={question} onChange={(e) => setQuestion(e.target.value)} />
        </label>
        <button disabled={busy}>{busy ? 'Reading the course…' : 'Ask'}</button>
      </form>
      <div aria-live="polite">
        {error && <p role="alert">{error}</p>}
        {answer && !answer.found && <p>The course does not answer this question.</p>}
        {answer?.found && (
          <>
            <p className="answer">{answer.text}</p>
            {answer.sources.map((source, index) => (
              <details key={index}>
                <summary>Page {source.page}</summary>
                <p>{source.text}</p>
              </details>
            ))}
          </>
        )}
      </div>
    </section>
  )
}

function Quiz({ courseId }: { courseId: string }) {
  const [questions, setQuestions] = useState<Question[]>([])
  const [choices, setChoices] = useState<Record<number, number>>({})
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function start() {
    setBusy(true)
    setError('')
    try {
      setQuestions((await createQuiz(courseId)).questions)
      setChoices({})
    } catch (e) {
      setError(message(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section>
      <h2>Test yourself</h2>
      <button onClick={start} disabled={busy}>
        {busy ? 'Writing the quiz…' : questions.length ? 'New quiz' : 'Create a quiz'}
      </button>
      {error && <p role="alert">{error}</p>}
      {questions.map((question, number) => {
        const chosen = choices[number]
        return (
          <fieldset key={number}>
            <legend>{question.question}</legend>
            {question.choices.map((choice, index) => (
              <label className="choice" key={index}>
                <input
                  type="radio"
                  name={`question-${number}`}
                  disabled={chosen !== undefined}
                  checked={chosen === index}
                  onChange={() => setChoices((all) => ({ ...all, [number]: index }))}
                />
                {choice}
              </label>
            ))}
            {chosen !== undefined && (
              <p role="status">
                {chosen === question.correctChoice
                  ? 'Correct.'
                  : `Not quite. The answer is: ${question.choices[question.correctChoice]}.`}{' '}
                See page {question.page}.
              </p>
            )}
          </fieldset>
        )
      })}
    </section>
  )
}

function AddCourse({ onAdded }: { onAdded: (course: Course) => void }) {
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = event.currentTarget
    const data = new FormData(form)
    setBusy(true)
    setError('')
    try {
      onAdded(await addCourse(String(data.get('title')), data.get('file') as File, String(data.get('password'))))
      form.reset()
    } catch (e) {
      setError(message(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section>
      <h2>Add a course</h2>
      <form onSubmit={submit}>
        <label>
          Title
          <input name="title" required maxLength={200} />
        </label>
        <label>
          PDF file, 20 MB at most
          <input name="file" type="file" accept="application/pdf" required />
        </label>
        <label>
          Teacher password
          <input name="password" type="password" required autoComplete="off" />
        </label>
        <button disabled={busy}>{busy ? 'Reading the PDF…' : 'Add course'}</button>
      </form>
      {error && <p role="alert">{error}</p>}
    </section>
  )
}
