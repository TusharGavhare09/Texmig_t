import React, {useContext} from 'react'
import {plans,assets} from '../assets/assets'
import {AppContext} from '../context/AppContext'
import axios from 'axios'
import {toast} from 'react-toastify'
import {motion} from "framer-motion"

const BuyCredit = () => {

  const {user, token, backendUrl, setShowLogin, loadCreditsData} = useContext(AppContext)

  const loadRazorpay = () => new Promise((resolve, reject) => {
    if (window.Razorpay) return resolve()
    const script = document.createElement('script')
    script.src = 'https://checkout.razorpay.com/v1/checkout.js'
    script.onload = resolve
    script.onerror = () => reject(new Error('Razorpay did not load'))
    document.body.appendChild(script)
  })

  const buy = async (planId) => {
    if (!user) return setShowLogin(true)
    try {
      await loadRazorpay()
      const { data } = await axios.post(backendUrl + '/api/payment/order', { planId }, { headers: { token } })
      if (!data.success) return toast.error(data.message)
      new window.Razorpay({
        key: data.key,
        amount: data.amount,
        currency: 'INR',
        name: 'Teximg',
        order_id: data.orderId,
        handler: async (response) => {
          const res = await axios.post(backendUrl + '/api/payment/verify', response, { headers: { token } })
          if (res.data.success) { toast.success(res.data.message); loadCreditsData() }
          else toast.error(res.data.message)
        },
      }).open()
    } catch (error) {
      toast.error(error.message)
    }
  }


  return (
    <motion.div
            initial={{opacity:0.2,y:200}}
    transition={{duration:1}}
    whileInView={{opacity:1,y:0}}
    viewport={{once:true}}

    className='min-h-[80vh] text-center pt-14 mb-10'>
      <button className='border border-gray-400 px-10 py-2 rounded-full mb-6'>Our Plans</button>
      <h1 className='text-center text-3xl font-medium mb-6 sm:
      mb-10'>Choose the plan</h1>

      <div className=' flex flex-wrap gap-6 justify-center teqxt-left'>
        {plans.map((item,index) => (
          <div key={index} className='bg-white drop shadow-sm 
          rounded-lg py-12 px-8 text-gray-600 hover:scale-105 
          transition-all duration-300'>
            <img width={40}  src={assets.logo_icon} alt='' />
            <p className='mt-3 mb-1 font-semibold'>{item.id}</p>
            <p className='text-sm'>{item.desc}</p>
            <p className='mt-6'>
              <span className='text-3xl font-medium'>₹ {item.price}</span>
               / {item.credits} credits</p>
                <button onClick={() => buy(item.id)} className='bg-black text-white px-10 py-2 mt-6 rounded-md
                 hover:bg-black-700 transition-all duration-300'>
                  {user ? 'Purchase' : 'Get Started'}</button>
          </div>
        ))}
      </div>
  
    </motion.div>
  )
}

export default BuyCredit
