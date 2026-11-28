import { createContext, useContext, useState, useEffect } from 'react'
import { getCities } from '../api/catalog'

const CityContext = createContext(null)

export function CityProvider({ children }) {
  const [cities,      setCities]      = useState([])
  const [selectedCity, setSelectedCity] = useState(
    () => JSON.parse(localStorage.getItem('tx_city') || 'null')
  )

  useEffect(() => {
    getCities().then(setCities).catch(() => {})
  }, [])

  const selectCity = (city) => {
    setSelectedCity(city)
    localStorage.setItem('tx_city', JSON.stringify(city))
  }

  return (
    <CityContext.Provider value={{ cities, selectedCity, selectCity }}>
      {children}
    </CityContext.Provider>
  )
}

export const useCity = () => useContext(CityContext)
