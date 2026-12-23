const imageFields = new Set(['avatar', 'img', 'goodsImg', 'userAvatar'])
const oldImageUrl = /^https?:\/\/[^/]+(\/files\/download\/[^/?#]+)$/i

export function normalizeImageUrls(data) {
  if (!data || typeof data !== 'object') return
  for (const [field, value] of Object.entries(data)) {
    if (imageFields.has(field) && typeof value === 'string') {
      data[field] = value.replace(oldImageUrl, '$1')
    } else if (value && typeof value === 'object') {
      normalizeImageUrls(value)
    }
  }
}
