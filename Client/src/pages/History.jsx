import { useContext, useEffect, useState } from 'react'
import axios from 'axios'
import { motion } from 'framer-motion'
import { toast } from 'react-toastify'
import { AppContext } from '../context/AppContext'

const History = () => {
  const { backendUrl, token } = useContext(AppContext)
  const [images, setImages] = useState([])

  useEffect(() => {
    if (!token) return
    axios.get(`${backendUrl}/api/image/history`, { headers: { token } })
      .then(({ data }) => setImages(data.images))
      .catch((error) => toast.error(error.message))
  }, [backendUrl, token])

  return (
    <motion.div initial={{ opacity: 0.2, y: 100 }} animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.5 }} className='min-h-[80vh] pt-14 text-center'>
      <h1 className='text-3xl font-medium mb-8'>My Images</h1>
      {images.length === 0 && <p className='text-gray-500'>No images yet</p>}
      <div className='flex flex-wrap gap-6 justify-center'>
        {token && images.map((item) => (
          <a key={item.id} href={item.image} download='image.png' className='w-56 hover:scale-105 transition-all duration-300'>
            <img src={item.image} alt={item.prompt} className='rounded-lg' />
            <p className='text-sm mt-2 text-gray-600'>{item.prompt}</p>
          </a>
        ))}
      </div>
    </motion.div>
  )
}

export default History
