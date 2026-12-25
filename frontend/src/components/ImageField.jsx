import { useState } from 'react';
import { filesApi } from '../services/api';
import { resolveAssetUrl } from '../services/apiClient';
import { useLanguage, useToast } from '../hooks/useApp';
import { FormField } from './CommonUi';
import { Modal } from './Modal';

function isPdfPath(path) {
  if (!path) return false;
  return String(path).split('?')[0].toLowerCase().endsWith('.pdf');
}

export function ImageUploadField({
  label,
  value,
  onChange,
  full = false,
  accept = 'image/*',
  placeholder,
}) {
  const { t } = useLanguage();
  const toast = useToast();
  const [uploading, setUploading] = useState(false);

  const allowPdf = String(accept).toLowerCase().includes('pdf');
  const isPdf = isPdfPath(value);

  const handleFileChange = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      const res = await filesApi.upload(file);
      onChange(res.fileUrl);
      toast.success(isPdfPath(res.fileUrl) ? t('documentUploaded') : t('imageUploaded'));
    } catch (err) {
      toast.error(err.message || t('uploadFailed'));
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  };

  return (
    <FormField label={label} full={full}>
      <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
        {value && (
          isPdf ? (
            <a
              href={resolveAssetUrl(value)}
              target="_blank"
              rel="noreferrer"
              className="badge badge-info"
              style={{ textDecoration: 'none', padding: '8px 10px' }}
            >
              PDF
            </a>
          ) : (
            <img
              src={resolveAssetUrl(value)}
              alt={label || 'Preview'}
              crossOrigin={String(resolveAssetUrl(value)).includes('/api/files/') ? 'anonymous' : undefined}
              style={{
                width: 44,
                height: 44,
                objectFit: 'cover',
                borderRadius: 8,
                border: '1px solid var(--border-color)',
                flexShrink: 0,
              }}
            />
          )
        )}
        <input
          className="form-input"
          style={{ flex: '1 1 180px' }}
          placeholder={placeholder || (allowPdf ? t('uploadFilePlaceholder') : t('uploadImagePlaceholder'))}
          value={value || ''}
          onChange={(e) => onChange(e.target.value)}
        />
        <label className="btn btn-secondary btn-sm" style={{ cursor: 'pointer' }}>
          <span>{uploading ? t('uploading') : (allowPdf ? t('chooseFile') : t('chooseImage'))}</span>
          <input
            type="file"
            accept={accept}
            onChange={handleFileChange}
            disabled={uploading}
            style={{ display: 'none' }}
          />
        </label>
      </div>
    </FormField>
  );
}

export function ImageThumb({ src, alt = 'Image', size = 40 }) {
  const [open, setOpen] = useState(false);
  if (!src) return <span style={{ color: 'var(--text-muted)' }}>—</span>;

  const resolved = resolveAssetUrl(src);
  if (isPdfPath(src)) {
    return (
      <a
        href={resolved}
        target="_blank"
        rel="noreferrer"
        className="btn btn-sm btn-secondary"
        style={{ padding: '4px 10px', textDecoration: 'none' }}
      >
        PDF ↗
      </a>
    );
  }
  return (
    <>
      <img
        src={resolved}
        alt={alt}
        crossOrigin={resolved.includes('/api/files/') ? 'anonymous' : undefined}
        onClick={() => setOpen(true)}
        style={{
          width: size,
          height: size,
          objectFit: 'cover',
          borderRadius: 8,
          border: '1px solid var(--border-color)',
          cursor: 'pointer',
          display: 'block',
        }}
      />
      <Modal open={open} title={alt} onClose={() => setOpen(false)}>
        <div style={{ textAlign: 'center' }}>
          <img
            src={resolved}
            alt={alt}
            crossOrigin={resolved.includes('/api/files/') ? 'anonymous' : undefined}
            style={{ maxWidth: '100%', maxHeight: '70vh', borderRadius: 12 }}
          />
        </div>
      </Modal>
    </>
  );
}
