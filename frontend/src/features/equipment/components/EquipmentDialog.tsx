import { Alert, Modal } from 'antd'
import { useRef, useState, type FormEvent, type ReactNode } from 'react'
import { errorMessage } from '../../../services/api-error'

export function EquipmentDialog({
  title,
  confirmText,
  onClose,
  onSave,
  children,
  danger,
}: {
  title: string
  confirmText: string
  onClose: () => void
  onSave: () => Promise<unknown>
  children: ReactNode
  danger?: boolean
}) {
  const running = useRef(false)
  const form = useRef<HTMLFormElement>(null)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<string>()

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (running.current) return
    running.current = true
    setPending(true)
    setError(undefined)
    try {
      await onSave()
    } catch (cause) {
      setError(errorMessage(cause))
    } finally {
      running.current = false
      setPending(false)
    }
  }

  return (
    <Modal
      open
      title={title}
      okText={confirmText}
      cancelText="Đóng"
      onOk={() => form.current?.requestSubmit()}
      onCancel={() => {
        if (!running.current) onClose()
      }}
      confirmLoading={pending}
      cancelButtonProps={{ disabled: pending }}
      okButtonProps={{ danger }}
    >
      <form className="equipment-form" ref={form} onSubmit={(event) => void submit(event)}>
        <fieldset disabled={pending}>{children}</fieldset>
        {error && <Alert type="error" showIcon title={error} />}
      </form>
    </Modal>
  )
}
