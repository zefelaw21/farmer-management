import { useLanguage } from '../hooks/useApp';

export function Modal({ open, title, onClose, children, footer, panelClassName = '' }) {
  if (!open) return null;

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" onClick={onClose}>
      <div className={`modal-panel ${panelClassName}`.trim()} onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 style={{ margin: 0, fontSize: 17 }}>{title}</h3>
          <button type="button" className="btn btn-sm btn-secondary" onClick={onClose}>
            ×
          </button>
        </div>
        <div className="modal-body">{children}</div>
        {footer && <div className="modal-footer">{footer}</div>}
      </div>
    </div>
  );
}

export function ConfirmDialog({ open, title, message, confirmLabel, danger = false, onConfirm, onCancel, loading = false }) {
  const { t } = useLanguage();
  return (
    <Modal
      open={open}
      title={title || t('confirm')}
      onClose={onCancel}
      footer={(
        <>
          <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={loading}>
            {t('cancel')}
          </button>
          <button
            type="button"
            className={`btn ${danger ? 'btn-danger' : 'btn-primary'}`}
            onClick={onConfirm}
            disabled={loading}
          >
            {confirmLabel || t('confirm')}
          </button>
        </>
      )}
    >
      <p style={{ margin: 0, color: 'var(--text-secondary)' }}>{message}</p>
    </Modal>
  );
}
