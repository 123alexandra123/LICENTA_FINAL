/** defineste structura datelor folosite pentru un animal in frontend */

export interface Animal {
  id?: number;
  name: string;
  species: string;
  breed?: string;
  age?: number;
  gender: string;
  description?: string;
  imageUrl?: string;
  status: string;
  dateArrived?: string;
  weight?: number;
  color?: string;
  vaccinated?: boolean;
  neutered?: boolean;
}
