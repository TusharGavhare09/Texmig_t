import { useContext, useEffect, useRef, useState } from 'react'
import axios from 'axios'
import { toast } from 'react-toastify'
import { AppContext } from '../context/AppContext'

const clamp = (v) => Math.max(0, Math.min(255, v))

const ImageTools = ({ image }) => {
  const { backendUrl, token, loadCreditsData } = useContext(AppContext)
  const canvasRef = useRef(null)
  const [source, setSource] = useState(image)
  const [light, setLight] = useState(0)
  const [luminance, setLuminance] = useState(0)
  const [texture, setTexture] = useState(0)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    const img = new Image()
    let cancelled = false
    img.onload = () => {
      if (cancelled) return
      const canvas = canvasRef.current
      const { width: w, height: h } = img
      canvas.width = w
      canvas.height = h
      const ctx = canvas.getContext('2d')
      ctx.drawImage(img, 0, 0)
      const data = ctx.getImageData(0, 0, w, h)
      const px = data.data
      const src = new Uint8ClampedArray(px)
      const gamma = Math.pow(2, -luminance / 100)
      for (let i = 0; i < px.length; i += 4) {
        const x = (i / 4) % w
        const y = Math.floor(i / 4 / w)
        const inside = x > 0 && x < w - 1 && y > 0 && y < h - 1
        for (let c = 0; c < 3; c++) {
          const j = i + c
          let v = src[j]
          if (inside && texture) {
            const around = (src[j - 4] + src[j + 4] + src[j - w * 4] + src[j + w * 4]) / 4
            v = clamp(v + (v - around) * (texture / 50))
          }
          px[j] = clamp(255 * Math.pow(v / 255, gamma) + light)
        }
      }
      ctx.putImageData(data, 0, 0)
    }
    img.src = source
    return () => { cancelled = true }
  }, [source, light, luminance, texture])

  const removeBackground = async () => {
    setBusy(true)
    try {
      const { data } = await axios.post(`${backendUrl}/api/image/remove-background`,
        { image: source }, { headers: { token } })
      if (data.success) setSource(data.resultImage)
      else toast.error(data.message)
      loadCreditsData()
    } catch (error) {
      toast.error(error.message)
    } finally {
      setBusy(false)
    }
  }

  const download = () => {
    const a = document.createElement('a')
    a.href = canvasRef.current.toDataURL('image/png')
    a.download = 'edited-image.png'
    a.click()
  }

  const sliders = [
    ['Light', light, setLight, -100],
    ['Luminance', luminance, setLuminance, -100],
    ['Texture', texture, setTexture, 0],
  ]

  return (
    <div className='mt-8 flex flex-col items-center gap-3 w-full max-w-md'>
      <canvas ref={canvasRef} className='max-w-full rounded' />
      {sliders.map(([label, value, setValue, min]) => (
        <label key={label} className='flex items-center gap-3 w-full'>
          <span className='w-24'>{label}</span>
          <input type='range' min={min} max='100' value={value} className='flex-1'
            onChange={(e) => setValue(Number(e.target.value))} />
        </label>
      ))}
      <div className='flex flex-wrap justify-center gap-3'>
        <button type='button' onClick={removeBackground} disabled={busy}
          className='border border-zinc-900 px-6 py-2 rounded-full'>
          {busy ? 'Removing...' : 'Remove Background (1 credit)'}
        </button>
        <button type='button' onClick={download} className='bg-zinc-900 text-white px-6 py-2 rounded-full'>
          Download Edited
        </button>
      </div>
    </div>
  )
}

export default ImageTools
