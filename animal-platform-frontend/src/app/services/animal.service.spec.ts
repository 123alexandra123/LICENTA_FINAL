/** verifică serviciul de animale pentru listare, filtrare, creare, actualizare, ștergere și încărcare de imagini */

import { TestBed } from '@angular/core/testing';
import {
  HttpClientTestingModule,
  HttpTestingController
} from '@angular/common/http/testing';
import { AnimalService } from './animal.service';
import { Animal } from '../models/animal.model';

describe('AnimalService', () => {
  let service: AnimalService;
  let httpMock: HttpTestingController;
  const API_URL = 'http://localhost:8080/api/animals';

  const mockAnimal: Animal = {
    id: 1,
    name: 'Rex',
    species: 'dog',
    breed: 'German Shepherd',
    age: 3,
    gender: 'MALE',
    status: 'AVAILABLE',
    description: 'Un caine prietenos',
    imageUrl: '/uploads/rex.jpg'
  };

  const mockAnimals: Animal[] = [
    mockAnimal,
    {
      id: 2,
      name: 'Whiskers',
      species: 'cat',
      breed: 'Persian',
      age: 2,
      gender: 'FEMALE',
      status: 'AVAILABLE',
      description: 'O pisica docila',
      imageUrl: '/uploads/whiskers.jpg'
    }
  ];

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [AnimalService]
    });
    service = TestBed.inject(AnimalService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });



  it('should be created', () => {
    expect(service).toBeTruthy();
  });



  it('getAllAnimals - face GET catre /api/animals si returneaza lista', () => {
    service.getAllAnimals().subscribe(animals => {
      expect(animals.length).toBe(2);
      expect(animals[0].name).toBe('Rex');
    });

    const req = httpMock.expectOne(API_URL);
    expect(req.request.method).toBe('GET');
    req.flush(mockAnimals);
  });

  it('getAllAnimals - returneaza lista goala cand nu exista animale', () => {
    service.getAllAnimals().subscribe(animals => {
      expect(animals).toEqual([]);
    });

    const req = httpMock.expectOne(API_URL);
    req.flush([]);
  });

  it('getFilteredAnimals - trimite doar filtrele definite ca query params', () => {
    service.getFilteredAnimals({
      species: 'dog',
      status: 'AVAILABLE',
      ageMin: 1,
      ageMax: 8,
      gender: 'MALE',
      query: 'rex'
    }).subscribe(animals => {
      expect(animals.length).toBe(1);
      expect(animals[0].name).toBe('Rex');
    });

    const req = httpMock.expectOne(request =>
      request.url === API_URL &&
      request.params.get('species') === 'dog' &&
      request.params.get('status') === 'AVAILABLE' &&
      request.params.get('ageMin') === '1' &&
      request.params.get('ageMax') === '8' &&
      request.params.get('gender') === 'MALE' &&
      request.params.get('query') === 'rex'
    );
    expect(req.request.method).toBe('GET');
    req.flush([mockAnimal]);
  });

  it('getFilteredAnimals - nu trimite parametri pentru filtre goale', () => {
    service.getFilteredAnimals({ species: '', query: '' }).subscribe();

    const req = httpMock.expectOne(request => request.url === API_URL);
    expect(req.request.params.keys().length).toBe(0);
    req.flush([]);
  });



  it('getAnimalById - face GET catre /api/animals/1', () => {
    service.getAnimalById(1).subscribe(animal => {
      expect(animal.id).toBe(1);
      expect(animal.name).toBe('Rex');
    });

    const req = httpMock.expectOne(`${API_URL}/1`);
    expect(req.request.method).toBe('GET');
    req.flush(mockAnimal);
  });

  it('getAnimalById - 404 propaga eroarea', () => {
    let errorStatus = 0;
    service.getAnimalById(999).subscribe({
      error: (err: any) => { errorStatus = err.status; }
    });

    const req = httpMock.expectOne(`${API_URL}/999`);
    req.flush('Not Found', { status: 404, statusText: 'Not Found' });

    expect(errorStatus).toBe(404);
  });



  it('getAvailableAnimals - face GET catre /api/animals/available', () => {
    service.getAvailableAnimals().subscribe(animals => {
      expect(animals.length).toBe(2);
    });

    const req = httpMock.expectOne(`${API_URL}/available`);
    expect(req.request.method).toBe('GET');
    req.flush(mockAnimals);
  });

  it('getDistinctSpecies - face GET catre /api/animals/species', () => {
    service.getDistinctSpecies().subscribe(species => {
      expect(species).toEqual(['Cat', 'Dog', 'Guinea Pig']);
    });

    const req = httpMock.expectOne(`${API_URL}/species`);
    expect(req.request.method).toBe('GET');
    req.flush(['Cat', 'Dog', 'Guinea Pig']);
  });

  it('getAnimalsByStatus - face GET catre /api/animals/status/AVAILABLE', () => {
    service.getAnimalsByStatus('AVAILABLE').subscribe(animals => {
      expect(animals.length).toBe(2);
      expect(animals.every(animal => animal.status === 'AVAILABLE')).toBeTrue();
    });

    const req = httpMock.expectOne(`${API_URL}/status/AVAILABLE`);
    expect(req.request.method).toBe('GET');
    req.flush(mockAnimals);
  });



  it('getAnimalsBySpecies - face GET catre /api/animals/species/dog', () => {
    service.getAnimalsBySpecies('dog').subscribe(animals => {
      expect(animals.length).toBe(1);
      expect(animals[0].species).toBe('dog');
    });

    const req = httpMock.expectOne(`${API_URL}/species/dog`);
    expect(req.request.method).toBe('GET');
    req.flush([mockAnimal]);
  });

  it('getAnimalsBySpecies - encodeaza speciile cu spatii in URL', () => {
    service.getAnimalsBySpecies('Guinea Pig').subscribe();

    const req = httpMock.expectOne(`${API_URL}/species/Guinea%20Pig`);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });



  it('createAnimal - face POST catre /api/animals si returneaza animalul creat', () => {
    const newAnimal = { ...mockAnimal };
    delete (newAnimal as any).id;

    service.createAnimal(newAnimal).subscribe(animal => {
      expect(animal.id).toBe(1);
      expect(animal.name).toBe('Rex');
    });

    const req = httpMock.expectOne(API_URL);
    expect(req.request.method).toBe('POST');
    expect(req.request.body.name).toBe('Rex');
    req.flush(mockAnimal);
  });



  it('updateAnimal - face PUT catre /api/animals/1', () => {
    const updated = { ...mockAnimal, name: 'Rex Updated' };

    service.updateAnimal(1, updated).subscribe(animal => {
      expect(animal.name).toBe('Rex Updated');
    });

    const req = httpMock.expectOne(`${API_URL}/1`);
    expect(req.request.method).toBe('PUT');
    req.flush(updated);
  });



  it('deleteAnimal - face DELETE catre /api/animals/1', () => {
    let completed = false;
    service.deleteAnimal(1).subscribe({ complete: () => { completed = true; } });

    const req = httpMock.expectOne(`${API_URL}/1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null);

    expect(completed).toBeTrue();
  });

  it('deleteAnimal - propaga eroarea 403 cand utilizatorul nu are drepturi', () => {
    let errorStatus = 0;
    service.deleteAnimal(1).subscribe({
      error: (err: any) => { errorStatus = err.status; }
    });

    const req = httpMock.expectOne(`${API_URL}/1`);
    req.flush('Forbidden', { status: 403, statusText: 'Forbidden' });

    expect(errorStatus).toBe(403);
  });



  it('updateAnimalStatus - face PATCH catre /api/animals/1/status', () => {
    service.updateAnimalStatus(1, 'ADOPTED').subscribe(animal => {
      expect(animal.status).toBe('ADOPTED');
    });

    const req = httpMock.expectOne(`${API_URL}/1/status`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toBe('ADOPTED');
    req.flush({ ...mockAnimal, status: 'ADOPTED' });
  });



  it('uploadAnimalImage - face POST multipart catre /api/animals/upload-image', () => {
    const file = new File(['abc'], 'rex.png', { type: 'image/png' });

    service.uploadAnimalImage(file).subscribe(response => {
      expect(response.imageUrl).toBe('/uploads/animals/rex.png');
    });

    const req = httpMock.expectOne(`${API_URL}/upload-image`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body instanceof FormData).toBeTrue();
    expect(req.request.body.get('file')).toBe(file);
    req.flush({ imageUrl: '/uploads/animals/rex.png' });
  });

  it('uploadAnimalImage - propaga eroarea 400 pentru fisier invalid', () => {
    const file = new File(['abc'], 'notes.txt', { type: 'text/plain' });
    let errorStatus = 0;

    service.uploadAnimalImage(file).subscribe({
      error: (err: any) => { errorStatus = err.status; }
    });

    const req = httpMock.expectOne(`${API_URL}/upload-image`);
    req.flush({ error: 'Only image files are allowed' }, { status: 400, statusText: 'Bad Request' });

    expect(errorStatus).toBe(400);
  });
});
