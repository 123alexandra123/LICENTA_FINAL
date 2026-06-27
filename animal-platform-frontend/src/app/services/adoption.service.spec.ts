/** verifica cererile HTTP si tratarea erorilor din serviciul pentru adoptii */

import { TestBed } from '@angular/core/testing';
import {
  HttpClientTestingModule,
  HttpTestingController
} from '@angular/common/http/testing';
import {
  AdoptionService,
  Adoption
} from './adoption.service';

describe('AdoptionService', () => {
  let service: AdoptionService;
  let httpMock: HttpTestingController;
  const API_URL = 'http://localhost:8080/api/adoptions';

  const mockAdoption: Adoption = {
    id: 1,
    animalId: 10,
    userId: 5,
    status: 'PENDING',
    message: 'As dori sa adopt acest animal.',
    requestDate: '2024-01-01T12:00:00Z'
  };

  const mockAdoptionList: Adoption[] = [
    mockAdoption,
    {
      id: 2,
      animalId: 11,
      userId: 6,
      status: 'APPROVED',
      message: 'Adoptat cu succes.',
      requestDate: '2024-01-02T10:00:00Z',
      responseDate: '2024-01-03T09:00:00Z'
    }
  ];

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [AdoptionService]
    });
    service = TestBed.inject(AdoptionService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });



  it('should be created', () => {
    expect(service).toBeTruthy();
  });



  it('createAdoptionRequest - face POST catre /api/adoptions', () => {
    const request: Adoption = {
      animalId: 10,
      userId: 5,
      status: 'PENDING',
      message: 'As dori sa adopt acest animal.'
    };

    service.createAdoptionRequest(request).subscribe(adoption => {
      expect(adoption.id).toBe(1);
      expect(adoption.status).toBe('PENDING');
    });

    const req = httpMock.expectOne(API_URL);
    expect(req.request.method).toBe('POST');
    expect(req.request.body.animalId).toBe(10);
    req.flush(mockAdoption);
  });



  it('getAllAdoptions - face GET catre /api/adoptions si returneaza lista', () => {
    service.getAllAdoptions().subscribe(adoptions => {
      expect(adoptions.length).toBe(2);
      expect(adoptions[0].status).toBe('PENDING');
    });

    const req = httpMock.expectOne(API_URL);
    expect(req.request.method).toBe('GET');
    req.flush(mockAdoptionList);
  });

  it('getAllAdoptions - returneaza lista goala cand nu exista adoptii', () => {
    service.getAllAdoptions().subscribe(adoptions => {
      expect(adoptions).toEqual([]);
    });

    const req = httpMock.expectOne(API_URL);
    req.flush([]);
  });



  it('getAdoptionsByAnimal - face GET catre /api/adoptions/animal/10', () => {
    service.getAdoptionsByAnimal(10).subscribe(adoptions => {
      expect(adoptions.length).toBe(1);
      expect(adoptions[0].animalId).toBe(10);
    });

    const req = httpMock.expectOne(`${API_URL}/animal/10`);
    expect(req.request.method).toBe('GET');
    req.flush([mockAdoption]);
  });



  it('getAdoptionsByUser - face GET catre /api/adoptions/user/5', () => {
    service.getAdoptionsByUser(5).subscribe(adoptions => {
      expect(adoptions.length).toBe(1);
      expect(adoptions[0].userId).toBe(5);
    });

    const req = httpMock.expectOne(`${API_URL}/user/5`);
    expect(req.request.method).toBe('GET');
    req.flush([mockAdoption]);
  });



  it('approveAdoption - face PATCH catre /api/adoptions/1 cu status APPROVED', () => {
    const approved: Adoption = { ...mockAdoption, status: 'APPROVED', responseDate: '2024-01-03T09:00:00Z' };

    service.approveAdoption(1, 'Felicitari!').subscribe(adoption => {
      expect(adoption.status).toBe('APPROVED');
    });

    const req = httpMock.expectOne(`${API_URL}/1`);
    expect(req.request.method).toBe('PATCH');
    req.flush(approved);
  });

  it('approveAdoption - trimite responseMessage si status in body', () => {
    service.approveAdoption(1, 'Felicitari!').subscribe();

    const req = httpMock.expectOne(`${API_URL}/1`);
    expect(req.request.body.responseMessage).toBe('Felicitari!');
    expect(req.request.body.status).toBe('APPROVED');
    req.flush({ ...mockAdoption, status: 'APPROVED' });
  });



  it('rejectAdoption - face PATCH catre /api/adoptions/1 cu status REJECTED', () => {
    const rejected: Adoption = { ...mockAdoption, status: 'REJECTED' };

    service.rejectAdoption(1, 'Conditii neindeplinite.').subscribe(adoption => {
      expect(adoption.status).toBe('REJECTED');
    });

    const req = httpMock.expectOne(`${API_URL}/1`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body.status).toBe('REJECTED');
    req.flush(rejected);
  });



  it('revokeApprovalAdoption - face PATCH catre /api/adoptions/1 cu status PENDING', () => {
    const revoked: Adoption = { ...mockAdoption, status: 'PENDING' };

    service.revokeApprovalAdoption(1, 'Am revocat aprobarea.').subscribe(adoption => {
      expect(adoption.status).toBe('PENDING');
    });

    const req = httpMock.expectOne(`${API_URL}/1`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body.status).toBe('PENDING');
    req.flush(revoked);
  });



  it('deleteAdoption - face DELETE catre /api/adoptions/1', () => {
    let completed = false;
    service.deleteAdoption(1).subscribe({ complete: () => { completed = true; } });

    const req = httpMock.expectOne(`${API_URL}/1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });

  it('deleteAdoption - eroare 404 cand adoptia nu exista', () => {
    let errorStatus = 0;
    service.deleteAdoption(999).subscribe({
      error: (err: any) => { errorStatus = err.status; }
    });

    const req = httpMock.expectOne(`${API_URL}/999`);
    req.flush('Not Found', { status: 404, statusText: 'Not Found' });

    expect(errorStatus).toBe(404);
  });
});
